package payroll.salaryHistory.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import payroll.common.validation.ValidDate;
import payroll.entity.SalaryHistory;

import java.time.LocalDate;
import java.util.List;

@Getter
public class SalaryHistoriesRequestDTO {
    private List<Long> ids;

    @NotBlank(message = "변경 종류를 입력해주세요")
    @Pattern(regexp = "시급|소정근로시간", message = "올바른 변경 종류를 입력해주세요")
    private String changeType;
    @NotNull(message = "변경할 값을 입력해주세요")
    private Integer newValue;
    @NotBlank(message = "변경된 적용일을 입력해주세요")
    @ValidDate(message = "올바른 적용일 입력해주세요")
    private String effectiveDate;
    @NotBlank(message = "시급 변경 사유를 입력해주세요")
    private String reason;

    @AssertTrue(message = "시급은 최저시급(10,320) 이상 80,000 이하의 정수로 입력해주세요")
    public boolean isValidHourlyWage(){
        if(changeType.equals("시급") || newValue == null){
            return true;
        }

        try{
            int hourlyWage = this.getNewValue();

            return hourlyWage >= 10320 && hourlyWage <= 80000;
        } catch(ArithmeticException e){
            return false;
        }
    }

    @AssertTrue(message = "소정근로시간은 1시간 이상 8시간 이하로 입력해주세요")
    public boolean isValidContractDailyWorkMinutes() {
        if (!"소정근로시간".equals(changeType) || newValue == null) {
            return true;
        }

        try {
            int contractDailyWorkHour = this.newValue;

            return contractDailyWorkHour >= 1 && contractDailyWorkHour <= 8;

        } catch (ArithmeticException e) {
            return false;
        }
    }


    public LocalDate getEffectiveDate(){
        return LocalDate.parse(effectiveDate);
    }

    public SalaryHistory toEntity(Long empId, int previousValue){
        return SalaryHistory.builder()
                .empId(empId)
                .changeType(this.changeType)
                .previousValue(previousValue)
                .newValue(this.newValue)
                .effectiveDate(LocalDate.parse(this.effectiveDate))
                .reason(this.reason)
                .build();
    }
}
