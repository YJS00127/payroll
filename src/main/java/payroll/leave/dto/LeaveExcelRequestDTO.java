package payroll.leave.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LeaveExcelRequestDTO {

    @NotBlank(message = "등록 유형을 선택해주세요")
    @Pattern(
            regexp = "^(ANNUAL|OTHER)$",
            message = "올바른 등록 유형을 선택해주세요"
    )
    private String type;

    @Pattern(
            regexp = "^(?!0000)[0-9]{4}-(0[1-9]|1[0-2])$",
            message = "올바른 연월을 입력해주세요"
    )
    private String yearMonth;

    @AssertTrue(message = "연월을 입력해주세요")
    public boolean isYearMonth(){
        if(type.equals("ANNUAL")){
            return yearMonth != null && !yearMonth.isBlank();
        }
        return true;
    }
}