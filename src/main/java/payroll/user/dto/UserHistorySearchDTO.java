package payroll.user.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserHistorySearchDTO {
    private String userId;
    private String modifiedBy;
    private String changeType;
}
