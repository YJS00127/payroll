package payroll.user.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import payroll.entity.User;
import payroll.user.UserRole;

@Getter
public class UserRequestDTO {
    @NotBlank(message = "사용자 이름을 입력해주세요")
    private String userName;
    @NotBlank(message = "아이디를 입력해주세요")
    private String userId;
    @NotBlank(message = "비밀번호를 입력해주세요")
    @Size(min = 8, message = "비밀번호는 8자 이상으로 입력해주세요")
    private String password;
    @NotBlank(message = "비밀번호를 다시 입력해주세요")
    @Size(min = 8, message = "비밀번호는 8자 이상으로 입력해주세요")
    private String passwordConfirm;
    @NotNull(message = "권한을 선택해주세요")
    private UserRole role;

    public User toEntity(){
        return User.builder()
                .userName(this.userName)
                .userId(this.userId)
                .password(this.password)
                .role(this.role)
                .build();
    }
}
