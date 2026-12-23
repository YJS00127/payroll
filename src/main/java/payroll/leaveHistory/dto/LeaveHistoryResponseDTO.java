package payroll.leaveHistory.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import payroll.entity.Employee;
import payroll.entity.LeaveHistory;
import payroll.leave.LeaveActionType;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@NoArgsConstructor
public class LeaveHistoryResponseDTO {
    private Long id;
    private int year;
    private int month;
    private String empName;
    private String empCode;
    private LeaveActionType actionType;
    private List<LeaveChangeDTO> changedLeave;
    private String reason;
    private String userId;
    private LocalDateTime createdAt;

    public LeaveHistoryResponseDTO(LeaveHistory leaveHistory, Employee emp, List<LeaveChangeDTO> changedLeave){
        this.id = leaveHistory.getId();
        this.year = leaveHistory.getYear();
        this.month = leaveHistory.getMonth();
        this.empName = emp.getName();
        this.empCode = emp.getCode();
        this.actionType = leaveHistory.getActionType();
        this.changedLeave = changedLeave;
        this.reason = leaveHistory.getReason();
        this.userId = leaveHistory.getUserId();
        this.createdAt = leaveHistory.getCreatedAt();
    }
}
