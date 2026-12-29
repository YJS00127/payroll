package payroll.deadline.dto;

import lombok.Getter;
import payroll.entity.Deadline;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
public class DeadlineHistoryResponseDTO {
    private int year;
    private int month;
    private String userId;
    private String reason;
    private LocalDate beforeDeadline;
    private LocalDate afterDeadline;
    private LocalDateTime createdAt;

    public DeadlineHistoryResponseDTO(Deadline deadline){
        this.year = deadline.getYear();
        this.month = deadline.getMonth();
        this.userId = deadline.getUserId();
        this.reason = deadline.getReason();
        this.beforeDeadline = deadline.getBeforeDeadline();
        this.afterDeadline = deadline.getAfterDeadline();
        this.createdAt = deadline.getCreatedAt();
    }
}
