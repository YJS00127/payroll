package payroll.dashboard.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.time.YearMonth;

@Getter
@Builder
public class DashboardResponseDTO {
    // 사원 현황
    private Long activeEmpCount;
    private Long newEmpCount;
    private Long retirementEmpCount;
    private Long deptCount;

    // 급여 현황
    private YearMonth payrollYearMonth;
    private Long payrollTargetCount;
    private Long registeredPayrollCount;
    private Long confirmedPayrollCount;
    private Long paidPayrollCount;

    // 당일 근태 현황
    private LocalDate attendanceDate;
    private Long attendanceCount;
    private Long lateCount;
    private Long absentCount;
    private Long leaveCount;

    // 마감 및 지급 일정
    private YearMonth deadlineYearMonth;
    private LocalDate deadlineDate;
    private String deadlineStatus;
    private LocalDate paymentDate;
}
