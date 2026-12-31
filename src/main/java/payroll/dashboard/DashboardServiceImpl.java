package payroll.dashboard;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import payroll.common.deadline.PayrollDeadline;
import payroll.dashboard.dto.DashboardResponseDTO;
import payroll.repository.*;

import java.time.LocalDate;
import java.time.YearMonth;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements  DashboardService{
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PayrollHistoryRepository payrollHistoryRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final DeadlineRepository deadlineRepository;
    private final PayrollDeadline payrollDeadline;

    public DashboardResponseDTO getDashboard(){
        YearMonth currentYearMonth = YearMonth.of(LocalDate.now().getYear(), LocalDate.now().getMonthValue());
        int year = currentYearMonth.getYear();
        int month = currentYearMonth.getMonthValue();

        LocalDate startDate = currentYearMonth.atDay(1);
        LocalDate endDate = currentYearMonth.atEndOfMonth();

        // 사원 현황
        Long activeEmpCount = employeeRepository.countActiveEmp();
        Long newEmpCount = employeeRepository.countNewEmp();
        Long retirementEmpCount = employeeRepository.countRetirementEmp();
        Long deptCount = departmentRepository.countDept();

        // 급여 현황
        Long payrollTargetCount = employeeRepository.countPayrollTarget(startDate, endDate);
        Long registeredPayrollCount = payrollHistoryRepository.countPayrollTarget(year, month);
        Long confirmedPayrollCount = payrollHistoryRepository.countConfirmedPayroll(year, month);
        Long paidPayrollCount = payrollHistoryRepository.countPaidPayroll(year, month);

        // 당일 근태 현황
        LocalDate attendanceDate = LocalDate.now();
        Long attendanceCount = attendanceRecordRepository.countAttendance();
        Long lateCount = attendanceRecordRepository.countLate();
        Long absentCount = attendanceRecordRepository.countAbsent();
        Long leaveCount = attendanceRecordRepository.countLeave();

        // 마감 및 지급 일정
        YearMonth deadlineYearMonth = currentYearMonth;
        LocalDate deadlineDate = payrollDeadline.getDeadLine(currentYearMonth);
        String deadlineStatus = payrollDeadline.getStatus(
                deadlineDate,
                deadlineRepository.findFirstDeadlineByYearMonth(year, month)
                        .orElse(null)
        );
        LocalDate paymentDate = payrollDeadline.getPaymentDate(currentYearMonth);

        return DashboardResponseDTO.builder()
                .activeEmpCount(activeEmpCount)
                .newEmpCount(newEmpCount)
                .retirementEmpCount(retirementEmpCount)
                .deptCount(deptCount)
                .payrollYearMonth(currentYearMonth)
                .payrollTargetCount(payrollTargetCount)
                .registeredPayrollCount(registeredPayrollCount)
                .confirmedPayrollCount(confirmedPayrollCount)
                .paidPayrollCount(paidPayrollCount)
                .attendanceDate(attendanceDate)
                .attendanceCount(attendanceCount)
                .lateCount(lateCount)
                .absentCount(absentCount)
                .leaveCount(leaveCount)
                .deadlineYearMonth(currentYearMonth)
                .deadlineDate(deadlineDate)
                .deadlineStatus(deadlineStatus)
                .paymentDate(paymentDate)
                .build();
    }

}
