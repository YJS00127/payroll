package payroll.payroll.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollRequestDTO {
    @NotBlank(message = "사원코드를 입력해주세요")
    private String empCode;
    @NotBlank(message = "급여 산정연월을 입력해주세요")
    @Pattern(
            regexp = "^(?!0000)[0-9]{4}-(0[1-9]|1[0-2])$",
            message = "올바른 연월을 입력해주세요"
    )
    private String yearMonth;
    private Integer retroactivePay;
    @PositiveOrZero(message = "미지급수당은 음수가 될 수 없습니다")
    private Integer unpaidAllowance;
    private String unpaidAllowanceReason;
    @PositiveOrZero(message = "식대는 음수가 될 수 없습니다")
    @Max(value = 20000, message = "20,000원 이하로 입력해주세요")
    @Min(value = 5000, message = "5,000원 이상으로 입력해주세요")
    private Integer dailyMealAllowance;
    @PositiveOrZero(message = "기타수당은 음수가 될 수 없습니다")
    private Integer otherAllowance;
    @PositiveOrZero(message = "퇴직정산소득세는 음수가 될 수 없습니다")
    private Integer retirementIncomeTax;
    @PositiveOrZero(message = "소득세는 음수가 될 수 없습니다")
    private Integer incomeTax;

    @AssertTrue(message = "미지급수당 발생 시 사유를 입력해주세요")
    public boolean isValidReasonNull() {
        if (unpaidAllowance == null || unpaidAllowance == 0) {
            return true;
        }

        return unpaidAllowanceReason != null && !unpaidAllowanceReason.isBlank();
    }

    @AssertTrue(message = "미지급수당 발생 시에만 사유를 입력해주세요")
    public boolean isValidReason() {
        if (unpaidAllowance != null && unpaidAllowance != 0) {
            return true;
        }

        return unpaidAllowanceReason == null || unpaidAllowanceReason.isBlank();
    }

    public int getYear(){
        return Integer.parseInt(yearMonth.split("-")[0]);
    }

    public int getMonth(){
        return Integer.parseInt(yearMonth.split("-")[1]);
    }
}
