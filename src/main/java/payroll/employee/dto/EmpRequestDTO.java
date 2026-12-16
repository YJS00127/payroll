package payroll.employee.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import payroll.common.validation.ValidDate;
import payroll.entity.Employee;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

@Getter
@Setter
public class EmpRequestDTO {
    @NotBlank(message = "부서를 선택해주세요")
    private String deptCode;
    @NotBlank(message = "사원명을 입력해주세요")
    @Size(max = 50, message = "50자 이하로 입력해주세요")
    private String name;
    @NotBlank(message = "생년월일을 입력해주세요")
    @ValidDate(message = "올바른 생년월일을 입력해주세요")
    private String birth;
    @Pattern(regexp = "부장|차장|과장|대리|사원|인턴|알바", message = "직급을 선택해주세요")
    private String rank;
    @NotBlank(message = "입사일을 입력해주세요")
    @ValidDate(message = "올바른 입사일을 입력해주세요")
    private String joiningDate;
    @Pattern(regexp = "남|여", message = "성별을 입력해주세요")
    private String gender;
    private LocalDateTime createdAt;
    @NotNull(message = "시급을 입력해주세요")
    @Max(value = 80000, message = "80,000원 이하로 입력해주세요")
    @Min(value = 10320, message = "최저시급(10,320₩) 미만일 수 없습니다")
    private Integer hourlyWage;
    @NotNull(message = "소정근로시간을 입력해주세요")
    @Max(value = 8, message = "8시간 이하로 입력해주세요")
    @Min(value = 1, message = "소정근로시간을 다시 입력해주세요")
    private Integer contractDailyWorkMinutes;
    @NotNull(message="월 평균 급여를 입력해주세요")
    @Max(value = 5000000, message = "5,000,000 이하로 입력해주세요")
    @Min(value = 0, message = "급여를 다시 입력해주세요")
    private Integer initialMonthlyIncome;

    public LocalDate getBirth(){
        return LocalDate.parse(birth);
    }

    public LocalDate getJoiningDate(){
        return LocalDate.parse(joiningDate);
    }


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

    public Employee toEntity(Long deptId, String code){
        return Employee.builder()
                .deptId(deptId)
                .name(this.name)
                .code(code)
                .birth(LocalDate.parse(this.birth))
                .rank(this.rank)
                .joiningDate(LocalDate.parse(this.joiningDate))
                .gender(this.gender)
                .hourlyWage(this.hourlyWage)
                .contractDailyWorkMinutes(this.contractDailyWorkMinutes * 60)
                .initialMonthlyIncome(this.initialMonthlyIncome)
                .build();
    }
}
