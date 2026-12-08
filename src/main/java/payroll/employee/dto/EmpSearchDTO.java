package payroll.employee.dto;

import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmpSearchDTO {
    private String keyword;
    private String deptName;
    private String rank;
    @Pattern(regexp = "재직|퇴사", message = "올바른 재직 상태를 선택해주세요")
    private String empState;
    private Integer hourlyWage;
}
