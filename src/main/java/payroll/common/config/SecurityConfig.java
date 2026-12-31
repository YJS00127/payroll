package payroll.common.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import payroll.common.security.CustomAuthenticationProvider;
import payroll.common.security.LoginFailureHandler;
import payroll.common.security.LoginSuccessHandler;

import java.io.IOException;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CustomAuthenticationProvider customAuthenticationProvider,
            LoginSuccessHandler loginSuccessHandler,
            LoginFailureHandler loginFailureHandler) throws Exception{
        http.authorizeHttpRequests(auth -> auth

                // -----------인증 없이 접근 가능한 경로----------- //
                .requestMatchers(
                        "/css/**",
                        "/js/**",
                        "/fonts/**",
                        "/images/**",
                        "/api/csrf",
                        "/setup",
                        "/api/setup"
                ).permitAll()

                // ---------------페이지 접근 권한--------------- //

                // 급여 명세서 페이지 권한 (모든 사용자 허가)
                .requestMatchers("/payslip")
                .authenticated()

                // 사용자 관리 (SUPER_ADMIN 전용)
                .requestMatchers("/user").
                hasRole("SUPER_ADMIN")

                // 부서 관리, 마감 관리 페이지 권한
                .requestMatchers("/dept", "/deadline").
                hasAnyRole("SUPER_ADMIN", "ADMIN")

                // 급여 관리 페이지 권한
                .requestMatchers("/salary", "/insurance", "/payroll")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "PAYROLL_MANAGER")

                // 휴가 관리 페이지 권한
                .requestMatchers("/leave")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER", "PAYROLL_MANAGER")

                // 사원, 근무 관리 페이지 권한
                .requestMatchers("/emp", "/work").
                hasAnyRole("SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER", "PAYROLL_MANAGER")


                // ----------------API 접근 권한---------------- //


                // 내 계정 관리
                .requestMatchers("/api/user/account/**")
                .authenticated()

                // 사용자 관리
                .requestMatchers("/api/user/**")
                .hasRole("SUPER_ADMIN")

                // 마감 관리
                .requestMatchers("/api/deadline/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN")

                // 사원 조회 및 검색
                .requestMatchers(HttpMethod.GET, "/api/emp")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER", "PAYROLL_MANAGER")
                // 그 외 사원 관리 기능
                .requestMatchers("/api/emp/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN")

                // 부서 관리 목록 조회 (공통 사용)
                .requestMatchers(HttpMethod.GET, "/api/dept")
                .authenticated()
                // 그 외 부서 관리 기능
                .requestMatchers("/api/dept/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN")

                // 근태 조회
                .requestMatchers(HttpMethod.GET, "/api/attendance")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER", "PAYROLL_MANAGER")
                // 그 외 근태 관리 기능
                .requestMatchers("/api/attendance/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER")

                // 근무 기록
                .requestMatchers("/api/work/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER", "PAYROLL_MANAGER")

                // 공제율 관리
                .requestMatchers("/api/insurance-rate/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "PAYROLL_MANAGER")

                // 급여 변경 이력 관리
                .requestMatchers("/api/salary/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "PAYROLL_MANAGER")

                // 휴가 관리
                .requestMatchers(HttpMethod.GET, "/api/leave-record", "/api/leave-usage")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER", "PAYROLL_MANAGER")
                .requestMatchers("/api/leave-record/**", "/api/leave-usage/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER")

                // 급여 관리
                .requestMatchers("/api/payroll/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "PAYROLL_MANAGER")

                // 급여명세서 조회 및 미리보기
                .requestMatchers(HttpMethod.GET, "/api/payslip", "/api/payslip/{id}")
                .authenticated()
                // 급여명세서 PDF 출력
                .requestMatchers(HttpMethod.POST, "/api/payslip/pdf")
                .authenticated()
                // 급여 확정, 확정 취소, 지급 확정
                .requestMatchers("/api/payslip/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "PAYROLL_MANAGER")

                .anyRequest().authenticated()
        );

        LoginUrlAuthenticationEntryPoint loginEntryPoint = new LoginUrlAuthenticationEntryPoint("/login");

        AccessDeniedHandlerImpl accessDeniedHandler = new AccessDeniedHandlerImpl();

        http.exceptionHandling(exception -> exception

                .authenticationEntryPoint((request, response, e) -> {
                    if(isProtectedApiRequest(request)){
                        writeApiError(response, 401, "로그인이 필요하거나 세션이 만료되었습니다");
                    } else{
                        loginEntryPoint.commence(request, response, e);
                    }
                })

                .accessDeniedHandler(((request, response, e) -> {
                    if(!isProtectedApiRequest(request)){
                        accessDeniedHandler.handle(request, response, e);
                        return;
                    }

                    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

                    if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken){
                        writeApiError(response, 401, "로그인이 필요하거나 세션이 만료되었습니다");
                    } else{
                        writeApiError(response, 403, "접근 권한이 없거나 유효하지 않은 요청입니다");
                    }
                }))
        );

        http.formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("userId")
                .passwordParameter("password")
                .successHandler(loginSuccessHandler)
                .failureHandler(loginFailureHandler)
                .permitAll())

                .logout(logout -> logout
                        .logoutSuccessUrl("/login")
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return http.build();
    }

    // 인증이 필요한 API 요청 여부
    private boolean isProtectedApiRequest(HttpServletRequest request) {

        String path = request.getServletPath();

        return path.startsWith("/api/")
                && !path.equals("/api/csrf")
                && !path.equals("/api/setup");
    }

    // API 오류 응답 생성
    private void writeApiError(HttpServletResponse response,
                               int status, String message) throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"message\":\"" + message + "\"}"
        );
    }
}
