package payroll.deadline.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import payroll.common.security.CustomUserDetails;
import payroll.entity.Deadline;

import java.time.LocalDate;

@Getter
public class ReconfirmDeadlineRequestDTO {
    private int year;
    private int month;
    @NotBlank(message = "재마감 사유를 입력해주세요")
    private String reason;

    public Deadline toEntity(CustomUserDetails userDetails, LocalDate beforeDeadline){
        return Deadline.builder()
                .year(this.year)
                .month(this.month)
                .userId(userDetails.getUsername())
                .reason(this.reason)
                .beforeDeadline(beforeDeadline)
                .afterDeadline(LocalDate.now())
                .build();
    }
}
