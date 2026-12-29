package payroll.deadline.dto;

import lombok.Getter;
import payroll.common.security.CustomUserDetails;
import payroll.entity.Deadline;

import java.time.LocalDate;

@Getter
public class DeadlineRequestDTO {
    private int year;
    private int month;
    private String reason;
    private LocalDate afterDeadline;

    public Deadline toEntity(CustomUserDetails userDetails, LocalDate beforeDeadline){
        return Deadline.builder()
                .year(this.year)
                .month(this.month)
                .userId(userDetails.getUsername())
                .reason(this.reason)
                .beforeDeadline(beforeDeadline)
                .afterDeadline(this.afterDeadline)
                .build();
    }
}
