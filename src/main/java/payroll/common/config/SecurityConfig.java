package payroll.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import payroll.common.security.CustomAuthenticationProvider;
import payroll.common.security.LoginFailureHandler;
import payroll.common.security.LoginSuccessHandler;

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
                // 비로그인 포함 전체 사용자
                .requestMatchers(
                        "/css/**",
                        "/js/**",
                        "/fonts/**",
                        "/images/**",
                        "/api/csrf",
                        "/setup",
                        "/api/setup"
                ).permitAll()
                // 내 계정 관리
                .requestMatchers("/api/user/account/**")
                .authenticated()

                // 사용자 관리 (SUPER_ADMIN 전용)
                .requestMatchers("/user", "/api/user/**").hasRole("SUPER_ADMIN")
                .anyRequest().authenticated()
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
}
