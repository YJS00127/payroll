package payroll.leaveHistory.dto;

import lombok.Getter;

@Getter
public class LeaveChangeDTO {
    private String field;
    private double previousLeave;
    private double currentLeave;

    public LeaveChangeDTO(String field, double previousLeave, double currentLeave){
        this.field = field;
        this.previousLeave = previousLeave;
        this.currentLeave = currentLeave;
    }
}
