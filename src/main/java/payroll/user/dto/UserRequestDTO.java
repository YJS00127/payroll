package payroll.user.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import payroll.user.UserRole;

@Getter
public class UserRequestDTO {
    @NotBlank(message = "사용자 이름을 입력해주세요")
    @Max(value = 50, message="사용자 이름은 50자 이하로 입력해주세요")
    private String userName;
    @NotBlank(message = "아이디를 입력해주세요")
    private String userId;
    @NotBlank(message = "비밀번호를 입력해주세요")
    @Min(value = 15, message = "비밀번호는 15자 이상으로 입력해주세요")
    private String password;
    @NotNull(message = "권한을 선택해주세요")
    private UserRole role;
}
