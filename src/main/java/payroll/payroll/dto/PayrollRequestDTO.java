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
    @NotNull(message = "급여 산정 연도를 입력해주세요")
    @Max(value = 2100, message = "기준연도를 다시 입력해주세요")
    @Min(value = 1900, message = "기준연도를 다시 입력해주세요")
    private Integer year;
    @NotNull(message = "급여 산정 월을 입력해주세요.")
    @Max(value = 12, message = "기준월을 다시 입력해주세요")
    @Min(value = 1, message = "기준월을 다시 입력해주세요")
    private Integer month;
    private Integer retroactivePay;
    @PositiveOrZero(message = "미지급수당은 음수가 될 수 없습니다")
    private Integer unpaidAllowance;
    private String unpaidAllowanceReason;
    @PositiveOrZero(message = "식대는 음수가 될 수 없습니다")
    private Integer dailyMealAllowance;
    @PositiveOrZero(message = "기타수당은 음수가 될 수 없습니다")
    private Integer otherAllowance;

    @PositiveOrZero(message = "퇴직정산소득세는 음수가 될 수 없습니다")
    private Integer retirementIncomeTax;
    @PositiveOrZero(message = "소득세는 음수가 될 수 없습니다")
    private Integer incomeTax;


}
