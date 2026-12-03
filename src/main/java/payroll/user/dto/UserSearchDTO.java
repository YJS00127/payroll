package payroll.user.dto;

import lombok.Getter;
import payroll.user.UserRole;

@Getter
public class UserSearchDTO {
    private String keyword;
    private UserRole role;
}
