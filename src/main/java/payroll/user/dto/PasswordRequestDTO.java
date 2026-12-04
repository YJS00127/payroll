package payroll.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Getter
public class PasswordRequestDTO {
    @NotBlank(message = "현재 비밀번호를 입력해주세요")
    private String currentPassword;

    @NotBlank(message = "새 비밀번호를 입력해주세요")
    private String newPassword;

    @NotBlank(message = "새 비밀번호 확인란을 입력해주세요")
    private String newPasswordConfirm;
}
