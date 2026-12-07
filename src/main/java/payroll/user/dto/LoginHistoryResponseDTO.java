package payroll.user.dto;

import lombok.Getter;
import payroll.entity.LoginHistory;

import java.time.LocalDateTime;

@Getter
public class LoginHistoryResponseDTO {
    private String userId;
    private String loginResult;
    private String failReason;
    private LocalDateTime createdAt;

    public LoginHistoryResponseDTO(LoginHistory loginHistory){
        this.userId = loginHistory.getUserId();
        this.loginResult = loginHistory.getLoginResult();
        this.failReason = loginHistory.getFailReason();
        this.createdAt = loginHistory.getCreatedAt();
    }
}
