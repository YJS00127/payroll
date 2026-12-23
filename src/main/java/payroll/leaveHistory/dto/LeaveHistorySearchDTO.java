package payroll.leaveHistory.dto;

import lombok.Getter;
import lombok.Setter;
import payroll.leave.LeaveActionType;

@Getter
@Setter
public class LeaveHistorySearchDTO {
    private String keyword;
    private Integer year;
    private Integer month;
    private LeaveActionType actionType;
}
