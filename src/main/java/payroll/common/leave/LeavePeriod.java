package payroll.common.leave;

import payroll.entity.Employee;

import java.time.LocalDate;
import java.time.YearMonth;

public class LeavePeriod {

    // 휴가 초기화 기준월 조회
    public static YearMonth getLeaveResetMonth(Employee emp, LocalDate date){
        YearMonth requestMonth = YearMonth.from(date);
        YearMonth joiningMonth = YearMonth.from(emp.getJoiningDate());
        YearMonth oneYearMonth = joiningMonth.plusYears(1);

        // 입사 1년 미만
        if(requestMonth.isBefore(oneYearMonth)){
            return joiningMonth;
        }

        // 입사 1주년이 포함된 연도
        if(requestMonth.getYear() == oneYearMonth.getYear()){
            return oneYearMonth;
        }

        // 입사 1주년 이후 다음 연도부터
        return YearMonth.of(requestMonth.getYear(), 1);
    }

    // 휴가 초기화 여부 확인
    public static boolean isLeaveReset(Employee emp, LocalDate date){
        YearMonth requestMonth = YearMonth.from(date);
        YearMonth oneYearMonth = YearMonth.from(
                emp.getJoiningDate().plusYears(1));

        boolean isFirstYear = requestMonth.equals(oneYearMonth);

        boolean isYearStart = date.getMonthValue() == 1
                && !requestMonth.isBefore(oneYearMonth);

        return isFirstYear || isYearStart;
    }
}