package payroll.leaveHistory.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import payroll.entity.LeaveHistory;

@Getter
@NoArgsConstructor
public class LeaveHistoryResponseDTO {
    private Long id;
    private int year;
    private int month;
    private String empName;
    private String empCode;
    private double accruedLeave;
    private String accruedReason;

    public LeaveHistoryResponseDTO(LeaveHistory leaveHistory, String empCode, String empName){
        this.id = leaveHistory.getId();
        this.year = leaveHistory.getYear();
        this.month = leaveHistory.getMonth();
        this.empName = empName;
        this.empCode = empCode;
        this.accruedLeave = leaveHistory.getAccruedLeave();
        this.accruedReason = leaveHistory.getAccruedReason();
    }
}
