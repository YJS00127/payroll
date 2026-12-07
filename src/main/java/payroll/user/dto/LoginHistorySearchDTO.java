package payroll.user.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class LoginHistorySearchDTO {
    private String userId;
    private String loginResult;
    private LocalDate createdAt;
}
