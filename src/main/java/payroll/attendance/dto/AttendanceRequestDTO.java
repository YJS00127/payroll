package payroll.attendance.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import payroll.entity.AttendanceRecord;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class AttendanceRequestDTO {
    @NotBlank(message = "사원코드를 입력해주세요")
    private String empCode;
    @PastOrPresent(message = "근태를 미리 등록할 수 없습니다")
    @NotNull(message = "근로일을 입력해주세요")
    private LocalDate workDate;
    private LocalTime checkIn;
    private LocalTime checkOut;
    @NotBlank(message = "근로 상태를 입력해주세요")
    @Pattern(regexp = "출근|지각|조퇴|결근|휴가|반차|반반차|병가",
            message = "근로 상태를 다시 선택해주세요")
    private String status;

    // 근로 상태가 결근, 병가, 휴가 일 때 제외 출퇴근 시간 필수
    @AssertTrue(message = "출근 시간을 입력해주세요")
    public boolean isValidCheckIn(){
        if("결근".equals(status) || "병가".equals(status) || "휴가".equals(status)){
            return true;
        }
        return checkIn != null;
    }

    @AssertTrue(message = "퇴근 시간을 입력해주세요")
    public boolean isValidCheckOut(){
        if("결근".equals(status) || "병가".equals(status) || "휴가".equals(status)){
            return true;
        }
        return checkOut != null;
    }

    // 근로 상태가 결근, 병가, 휴가 일 때 출퇴근 시간 입력 불가
    @AssertTrue(message = "결근, 병가, 휴가에는 출퇴근 시간을 입력할 수 없습니다")
    public boolean isValidNonWorKTime(){
        if(status.equals("결근") || status.equals("병가") || status.equals("휴가")){
            return checkIn == null && checkOut == null;
        }
        return true;
    }

    public AttendanceRecord toEntity(Long empId, int workMinutes, int overtimeWorkMinutes, int holidayWorkMinutes){
        return AttendanceRecord.builder()
                .empId(empId)
                .workDate(this.workDate)
                .workMinutes(workMinutes)
                .overtimeWorkMinutes(overtimeWorkMinutes)
                .holidayWorkMinutes(holidayWorkMinutes)
                .checkIn(this.checkIn)
                .checkOut(this.checkOut)
                .status(this.status)
                .build();
    }
}
