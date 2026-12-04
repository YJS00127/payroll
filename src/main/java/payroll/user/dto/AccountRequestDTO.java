package payroll.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AccountRequestDTO {
    @NotBlank(message = "사용자 이름을 입력해주세요")
    @Size(max = 50, message = "사용자 이름은 50자 이하로 입력해주세요")
    private String userName;
}
