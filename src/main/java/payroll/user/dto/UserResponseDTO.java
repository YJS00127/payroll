package payroll.user.dto;

import lombok.Getter;
import payroll.entity.User;
import payroll.user.UserRole;

import java.time.LocalDateTime;

@Getter
public class UserResponseDTO {
    private Long id;
    private String userName;
    private String userId;
    private UserRole role;
    private boolean permanentLock;
    private LocalDateTime lastLoginAt;
    private LocalDateTime lockedUntil;

    public UserResponseDTO(User user){
        this.id = user.getId();
        this.userName = user.getUserName();
        this.userId = user.getUserId();
        this.role = user.getRole();
        this.permanentLock = user.getLoginFailCount() >= 15;
        this.lastLoginAt = user.getLastLoginAt();
        this.lockedUntil = user.getLockedUntil();
    }
}
