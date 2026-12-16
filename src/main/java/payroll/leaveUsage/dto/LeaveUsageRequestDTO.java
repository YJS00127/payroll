package payroll.leaveUsage.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import payroll.common.validation.DateCondition;
import payroll.common.validation.ValidDate;
import payroll.entity.LeaveUsage;

import java.time.LocalDate;

@Getter
@Setter
public class LeaveUsageRequestDTO {
    @NotBlank(message = "사원코드를 입력해주세요")
    private String empCode;
    @NotBlank(message = "휴가 시작일을 입력해주세요")
    @ValidDate(condition = DateCondition.FUTURE_OR_PRESENT, message = "올바른 휴가 시작일을 입력해주세요")
    private String startDate;
    @NotBlank(message = "휴가 종료일을 입력해주세요")
    @ValidDate(condition = DateCondition.FUTURE_OR_PRESENT, message = "올바른 휴가 종료일을 입력해주세요")
    private String endDate;
    @Pattern(regexp = "휴가|반차|반반차", message = "휴가 종류를 선택해주세요")
    private String leaveType;

    public LocalDate getStartDate(){
        return LocalDate.parse(startDate);
    }

    public LocalDate getEndDate(){
        return LocalDate.parse(endDate);
    }

    public LeaveUsage toEntity(Long empId, double usedDays){
        return LeaveUsage.builder()
                .empId(empId)
                .startDate(LocalDate.parse(this.startDate))
                .endDate(LocalDate.parse(this.endDate))
                .usedDays(usedDays)
                .leaveType(this.leaveType)
                .build();
    }
}
