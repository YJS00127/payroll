package payroll.salaryHistory.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import payroll.common.validation.ValidDate;
import payroll.entity.SalaryHistory;

import java.time.LocalDate;
import java.util.List;

@Getter
public class SalaryHistoriesRequestDTO {
    private List<Long> ids;
    @NotNull(message = "변경될 시급을 입력해주세요")
    @Max(value = 80000, message = "80,000원 이하로 입력해주세요")
    @Min(value = 10320, message = "최저시급(10,320₩) 미만일 수 없습니다")
    private Integer hourlyWage;
    @NotBlank(message = "변경된 시급 적용일을 입력해주세요")
    @ValidDate(message = "올바른 변경 시급 적용일 입력해주세요")
    private String effectiveDate;
    @NotBlank(message = "시급 변경 사유를 입력해주세요")
    private String reason;

    public LocalDate getEffectiveDate(){
        return LocalDate.parse(effectiveDate);
    }

    public SalaryHistory toEntity(Long empId, int previousHourlyWage){
        return SalaryHistory.builder()
                .empId(empId)
                .previousHourlyWage(previousHourlyWage)
                .newHourlyWage(this.hourlyWage)
                .effectiveDate(LocalDate.parse(this.effectiveDate))
                .reason(this.reason)
                .build();
    }
}
