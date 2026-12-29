package payroll.deadline.dto;

import lombok.Getter;
import payroll.entity.Deadline;

import java.time.LocalDate;

@Getter
public class DeadlineResponseDTO {
    private int year;
    private int month;
    private String status;
    private LocalDate deadlineDate;
    private LocalDate afterDeadline;

    public DeadlineResponseDTO(int year, int month, String status, LocalDate deadlineDate, Deadline deadline){
        this.year = year;
        this.month = month;
        this.status = status;
        this.deadlineDate = deadlineDate;
        this.afterDeadline = deadline == null ? null : deadline.getAfterDeadline();
    }
}
