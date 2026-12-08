package payroll.employee.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import payroll.entity.Employee;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
public class EmpRequestDTO {
    @NotBlank(message = "부서명을 입력해주세요")
    private String deptName;
    @NotBlank(message = "사원명을 입력해주세요")
    private String name;
    @NotBlank(message = "사원코드를 입력해주세요")
    private String code;
    @NotNull(message = "생년월일을 입력해주세요")
    @Past(message = "생년월일을 다시 입력해주세요")
    private LocalDate birth;
    @NotBlank(message = "직급을 입력해주세요")
    @Pattern(regexp = "부장|차장|과장|대리|사원|인턴|알바", message = "직급을 다시 입력해주세요")
    private String rank;
    @NotNull(message = "입사일을 입력해주세요")
    private LocalDate joiningDate;
    @NotNull(message = "성별을 입력해주세요")
    @Pattern(regexp = "남|여", message = "올바르지 않은 성별입니다")
    private String gender;
    private String deleteYn;
    private LocalDateTime createdAt;
    @NotNull(message = "시급을 입력해주세요")
    @Max(value = 80000, message = "시급을 다시 입력해주세요")
    @Min(value = 0, message = "시급은 음수일 수 없습니다.")
    private int hourlyWage;
    @NotNull(message = "소정근로시간을 입력해주세요")
    @Min(value = 1, message = "소정근로시간을 다시 입력해주세요")
    private int contractDailyWorkMinutes;
    @NotNull(message="계약 평균 급여를 입력해주세요")
    @Max(value = 5000000, message = "급여를 다시 입력해주세요")
    @Min(value = 500000, message = "급여를 다시 입력해주세요")
    private int initialMonthlyIncome;


    @AssertTrue(message = "입사일 기준 만 15세 이상이어야 합니다")
    public boolean isValidBirth() {
        if (birth == null || joiningDate == null) {
            return true;
        }

        return !birth.plusYears(15).isAfter(joiningDate);
    }

    public Employee toEntity(Long deptId){
        return Employee.builder()
                .deptId(deptId)
                .name(this.name)
                .code(this.code)
                .birth(this.birth)
                .rank(this.rank)
                .joiningDate(this.joiningDate)
                .gender(this.gender)
                .hourlyWage(this.hourlyWage)
                .contractDailyWorkMinutes(this.contractDailyWorkMinutes * 60)
                .initialMonthlyIncome(this.initialMonthlyIncome)
                .build();
    }
}
