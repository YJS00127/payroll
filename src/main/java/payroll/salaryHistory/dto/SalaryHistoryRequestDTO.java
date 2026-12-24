package payroll.salaryHistory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import payroll.common.validation.ValidDate;
import payroll.entity.SalaryHistory;

import java.time.LocalDate;

@Getter
@Setter
public class SalaryHistoryRequestDTO {
    private Long empId;

    @NotNull(message = "변경 항목을 선택해주세요")
    private String changeType;

    private Integer previousValue;
    @NotNull(message="변경할 값을 입력해주세요")
    private Integer newValue;
    @NotBlank(message="변경 적용일을 입력해주세요")
    @ValidDate(message = "올바른 변경 시급 적용일을 입력해주세요")
    private String effectiveDate;
    @NotBlank   (message="변경 사유를 입력해주세요")
    private String reason;

    public LocalDate getEffectiveDate(){
        return LocalDate.parse(effectiveDate);
    }

    public SalaryHistory toEntity(){
        return SalaryHistory.builder()
                .empId(this.empId)
                .changeType(this.changeType)
                .previousValue(this.previousValue)
                .newValue(hoursToMinutes(this.changeType, this.newValue))
                .effectiveDate(LocalDate.parse(this.effectiveDate))
                .reason(this.reason)
                .build();
    }

    public int hoursToMinutes(String changeType, int newValue){
        if(changeType.equals("소정근로시간")){
            newValue = newValue*60;
        }

        return newValue;
    }
}
