package payroll.user.dto;

import lombok.Getter;
import lombok.Setter;
import payroll.user.UserRole;

@Getter
@Setter
public class UserSearchDTO {
    private String keyword;
    private UserRole role;
}
