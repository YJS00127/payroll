package payroll.payroll.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PayrollExcelRequestDTO {
    @NotBlank(message = "급여 산정연월을 입력해주세요")
    @Pattern(
            regexp = "^(?!0000)[0-9]{4}-(0[1-9]|1[0-2])$",
            message = "올바른 연월을 입력해주세요"
    )
    private String yearMonth;

}
