package payroll.deadline.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import payroll.common.security.CustomUserDetails;
import payroll.entity.Deadline;

import java.time.LocalDate;

@Getter
public class DeadlineRequestDTO {
    @NotNull(message = "연장될 마감 기한 연도를 입력해주세요")
    private Integer year;
    @NotNull(message = "연장될 마감 기한 월을 입력해주세요")
    private Integer month;
    @NotBlank(message = "마감 연장 사유를 입력해주세요")
    private String reason;
    @NotNull(message = "마감 연장 기한을 입력해주세요")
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
