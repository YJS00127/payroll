package payroll.common.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import org.springframework.security.core.AuthenticationException;
import payroll.entity.LoginHistory;
import payroll.user.UserService;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final UserService userService;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException, ServletException {

        String errorMessage;
        String errorType;
        String failReason;

        if(exception instanceof UsernameNotFoundException) {
            errorMessage = "아이디 또는 비밀번호를 다시 입력해주세요";
            errorType = "invalid_credentials";
            failReason = "존재하지 않는 아이디";
            log.warn("존재하지 않는 사용자: {}", exception.getMessage());
        } else if(exception instanceof BadCredentialsException) {
            errorMessage = "아이디 또는 비밀번호를 다시 입력해주세요";
            errorType = "invalid_credentials";
            failReason = "비밀번호 불일치";
            log.warn("비밀 번호 불일치: {}", exception.getMessage());
        } else if(exception instanceof LockedException){
            errorMessage = "잠금 상태의 계정입니다";
            errorType = "locked_account";
            failReason = "잠금 상태 계정 로그인 시도";
            log.warn(exception.getMessage());
        } else {
            errorMessage = "알 수 없는 오류가 발생했습니다";
            errorType = "unknown_error";
            failReason = "기타 인증 오류";
            log.error("알 수 없는 오류: {}", exception.getMessage());
        }

        log.debug("errorType: {}, failReason: {}", errorType, failReason);

        String userId = request.getParameter("userId");

        userService.loginFailure(userId, failReason, exception instanceof BadCredentialsException);

        HttpSession session = request.getSession(false);
        if(session != null){
            session.invalidate();
        }

        session = request.getSession(true);

        session.setAttribute("loginErrorType", errorType);
        session.setAttribute("loginErrorMessage", errorMessage);

        response.sendRedirect(request.getContextPath() + "/login?error");
    }
}
