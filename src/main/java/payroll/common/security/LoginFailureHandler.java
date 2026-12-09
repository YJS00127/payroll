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
import payroll.entity.User;
import payroll.repository.UserRepository;
import payroll.user.UserService;

import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final UserService userService;
    private final UserRepository userRepository;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException, ServletException {

        String errorMessage;
        String errorType;
        String failReason;

        String userId = request.getParameter("userId");

        if(exception instanceof UsernameNotFoundException) {
            errorMessage = "아이디 또는 비밀번호를 다시 입력해주세요";
            errorType = "invalid_credentials";
            failReason = "존재하지 않는 아이디";
            log.warn("존재하지 않는 사용자: {}", exception.getMessage());
        } else if(exception instanceof BadCredentialsException) {
            errorMessage = "아이디 또는 비밀번호를 다시 입력해주세요";

            User user = userService.loginFailure(userId);

            if(user != null) {
                int loginFailCount = user.getLoginFailCount();

                if(loginFailCount >= 15){
                    errorMessage = "계정이 영구 잠금되었습니다. 관리자에게 문의해주세요";
                } else if(loginFailCount == 5 || loginFailCount == 10){
                    errorMessage = "계정이 잠겼습니다. "
                            + user.getLockedUntil().format(DateTimeFormatter.ofPattern("MM월 dd일 HH:mm"))
                            + "부터 다시 로그인할 수 있습니다";
                } else if(loginFailCount > 1){
                    int remainingCount = 5 - (loginFailCount%5);

                    String lockTime = switch (loginFailCount / 5){
                        case 0 -> "5분간";
                        case 1 -> "10분간";
                        default -> "영구적으로";
                    };

                    errorMessage = remainingCount + "회 더 실패 시 계정이 " + lockTime + " 잠깁니다";
                }
            }
            errorType = "invalid_credentials";
            failReason = "비밀번호 불일치";
            log.warn("비밀 번호 불일치: {}", exception.getMessage());
        } else if(exception instanceof LockedException){
            errorMessage = "잠금 상태의 계정입니다";
            errorType = "locked_account";
            failReason = "잠금 상태 계정 로그인 시도";

            User user = userRepository.findByUserIdAndDeleteYn(userId)
                    .orElse(null);

            if(user != null){
                if(user.getLoginFailCount() >= 15){
                    errorMessage = "계정이 영구 잠금되었습니다. 관리자에게 문의해주세요";
                } else if(user.getLoginFailCount() != 0){
                    errorMessage = "계정이 잠겨 있습니다. "
                            + user.getLockedUntil().format(DateTimeFormatter.ofPattern("MM월 dd일 HH:mm"))
                            + "이후 다시 로그인할 수 있습니다";
                }
            }

            log.warn("계정 잠금 : {}", exception.getMessage());
        } else {
            errorMessage = "알 수 없는 오류가 발생했습니다";
            errorType = "unknown_error";
            failReason = "기타 인증 오류";
            log.error("기타 인증 오류: {}", exception.getMessage());
        }

        log.debug("errorType: {}, failReason: {}", errorType, failReason);

        userService.loginFailureHistory(userId, failReason, exception instanceof BadCredentialsException);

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
