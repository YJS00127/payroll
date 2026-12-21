package payroll.leave.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import payroll.entity.LeaveRecord;

@Getter
@Setter
public class LeaveRequestDTO {
    @NotBlank(message = "사원 코드를 입력해주세요")
    private String empCode;
    @NotBlank(message = "휴가 발생연월을 입려해주세요")
    @Pattern(
            regexp = "^(?!0000)[0-9]{4}-(0[1-9]|1[0-2])$",
            message = "올바른 연월을 입력해주세요"
    )
    private String yearMonth;
    @NotNull(message = "발생 휴가를 입력해주세요")
    @Max(value = 70, message = "발생 월차를 다시 입력해주세요")
    @PositiveOrZero(message="발생 휴가는 음수가 될 수 없습니다")
    private Double accruedLeave;
    @NotBlank(message = "휴가 발생 사유를 입력해주세요")
    private String accruedReason;

    public int getYear(){
        return Integer.parseInt(yearMonth.split("-")[0]);
    }

    public int getMonth(){
        return Integer.parseInt(yearMonth.split("-")[1]);
    }

    public LeaveRecord toEntity(Long empId, double carriedLeave) {
        return LeaveRecord.builder()
                .empId(empId)
                .year(getYear())
                .month(getMonth())
                .totalLeave(carriedLeave + this.accruedLeave)
                .accruedLeave(this.accruedLeave)
                .build();
    }
}
