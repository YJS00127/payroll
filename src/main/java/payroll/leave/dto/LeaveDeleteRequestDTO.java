package payroll.leave.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

import java.util.List;

@Getter
public class LeaveDeleteRequestDTO {
    private List<Long> ids;
    @NotBlank(message = "휴가 삭제 사유를 입력해주세요")
    private String reason;
}
