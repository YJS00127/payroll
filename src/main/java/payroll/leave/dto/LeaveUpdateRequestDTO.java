package payroll.leave.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;

@Getter
public class LeaveUpdateRequestDTO {
    @NotBlank(message = "사원 정보가 비어있습니다")
    private String empCode;
    @Max(value = 50, message = "총 휴가를 다시 입력해주세요")
    @Min(value = 0, message = "총 휴가는 음수가 될 수 없습니다")
    private Integer totalLeave;
    @Max(value = 30, message = "사용 휴가를 다시 입력해주세요")
    @Min(value = 0, message = "사용 휴가는 음수가 될 수 없습니다")
    private double usedLeave;
    @Max(value = 30, message = "발생 휴가를 다시 입력해주세요")
    @Min(value = 0, message = "발생 휴가는 음수가 될 수 없습니다")
    private Integer accruedLeave;
    @NotBlank(message = "기준 연월을 입력해주세요")
    @Pattern(
            regexp = "^(?!0000)[0-9]{4}-(0[1-9]|1[0-2])$",
            message = "올바른 연월을 입력해주세요"
    )
    private String yearMonth;
    @NotBlank(message = "수정 사유를 입력해주세요")
    private String reason;

    public int getYear(){
        return Integer.parseInt(yearMonth.split("-")[0]);
    }

    public int getMonth(){
        return Integer.parseInt(yearMonth.split("-")[1]);
    }
}
