package payroll.common.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import payroll.entity.User;
import payroll.user.UserService;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserService userService;
    private final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        String userId = userDetails.getUsername();
        String role = userDetails.getAuthorities()
                .stream()
                .findFirst()
                .orElseThrow()
                .getAuthority();

        userService.loginSuccess(userId);

        log.debug("'{}' 로그인 성공", userId);

        HttpSession session = request.getSession(false);

        if(session != null){
            session.removeAttribute("loginErrorType");
            session.removeAttribute("loginErrorMessage");
        }

        String uri = switch (role){
            case "ROLE_SUPER_ADMIN", "ROLE_ADMIN" -> "/emp";
            case "ROLE_ATTENDANCE_MANAGER" -> "/attendance";
            case "ROLE_PAYROLL_MANAGER" -> "/payroll";
            case "ROLE_USER" -> "/payslip";
            default -> "/";
        };

        redirectStrategy.sendRedirect(request, response, uri);
    }

}
