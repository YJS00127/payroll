package payroll.leaveUsage.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import payroll.entity.LeaveUsage;

import java.time.LocalDate;

@Getter
@Setter
public class LeaveUsageRequestDTO {
    @NotBlank(message = "사원코드를 입력해주세요")
    private String empCode;
    @FutureOrPresent(message = "과거 날짜에 휴가를 등록할 수 없습니다")
    @NotNull(message = "휴가 시작일을 입력해주세요")
    private LocalDate startDate;
    @FutureOrPresent(message = "과거 날짜에 휴가를 등록할 수 없습니다")
    @NotNull(message = "휴가 종료일을 입력해주세요")
    private LocalDate endDate;
    @Pattern(regexp = "휴가|반차|반반차", message = "휴가 종류를 선택해주세요")
    private String leaveType;

    public LeaveUsage toEntity(Long empId, double usedDays){
        return LeaveUsage.builder()
                .empId(empId)
                .startDate(this.startDate)
                .endDate(this.endDate)
                .usedDays(usedDays)
                .leaveType(this.leaveType)
                .build();
    }
}
