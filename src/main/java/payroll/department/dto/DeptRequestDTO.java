package payroll.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import payroll.common.validation.ValidDate;
import payroll.entity.Department;

import java.time.LocalDate;

@Getter
@NoArgsConstructor
public class DeptRequestDTO {
    @NotBlank(message="부서명을 입력해주세요")
    @Size(max = 20, message="20자 이하로 입력해주세요")
    private String name;

    @NotBlank(message="부서생성일을 입력해주세요")
    @ValidDate(message = "올바른 부서생성일을 입력해주세요")
    private String createdDeptDate;

    public LocalDate getCreatedDeptDate() {
        return LocalDate.parse(createdDeptDate);
    }

    public Department toEntity(){
        return Department.builder()
                .name(this.name)
                .createdDeptDate(LocalDate.parse(this.createdDeptDate))
                .build();
    }
}
