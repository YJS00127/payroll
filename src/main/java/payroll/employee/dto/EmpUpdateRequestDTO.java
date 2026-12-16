package payroll.employee.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import payroll.common.validation.ValidDate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Getter
@NoArgsConstructor
public class EmpUpdateRequestDTO {
    @NotBlank(message = "부서를 선택해주세요")
    private String deptCode;
    @NotBlank(message = "사원명을 입력해주세요")
    private String name;
    @NotNull(message = "생년월일을 입력해주세요")
    @ValidDate(message = "올바른 생년월일을 입력해주세요")
    private String birth;
    @Pattern(regexp = "부장|차장|과장|대리|사원|인턴|알바", message = "직급을 선택해주세요")
    private String rank;
    @NotNull(message = "입사일을 입력해주세요")
    @ValidDate(message = "올바른 입사일을 입력해주세요")
    private String joiningDate;
    @Pattern(regexp = "남|여", message = "성별을 입력해주세요")
    private String gender;
    @NotNull(message = "소정근로시간을 입력해주세요")
    @Max(value = 8, message = "8시간 이하로 입력해주세요")
    @Min(value = 1, message = "소정근로시간을 다시 입력해주세요")
    private BigDecimal contractDailyWorkHour;
    @NotNull(message = "월 평균 급여를 입력해주세요")
    @Max(value = 5000000, message = "5,000,000 이하로 입력해주세요")
    @Min(value = 0, message = "급여를 다시 입력해주세요")
    private Integer initialMonthlyIncome;

    @AssertTrue(message = "입사일 기준 만 15세 이상이어야 합니다")
    public boolean isBirth() {
        if (birth == null || joiningDate == null) {
            return true;
        }

        try {
            return !getBirth().plusYears(15).isAfter(getJoiningDate());
        } catch (DateTimeParseException e) {
            return true;
        }
    }

    public LocalDate getBirth(){
        return LocalDate.parse(this.birth);
    }

    public LocalDate getJoiningDate(){
        return LocalDate.parse(this.joiningDate);
    }
}
