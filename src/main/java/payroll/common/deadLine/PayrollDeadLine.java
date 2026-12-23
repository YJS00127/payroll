package payroll.common.deadLine;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import payroll.holiday.HolidayService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;

@Component
@RequiredArgsConstructor
public class PayrollDeadLine {
    private final HolidayService holidayService;

    public LocalDate getDeadLine(YearMonth targetMonth){
        LocalDate date = targetMonth.plusMonths(1).atDay(1);

        int workingDays = 0;

        while(true){
            if(date.getDayOfWeek() != DayOfWeek.SATURDAY &&
                    date.getDayOfWeek() != DayOfWeek.SUNDAY &&
                    !holidayService.isHoliday(date)){
                workingDays++;
            }

            if(workingDays == 3){
                return date;
            }

            date = date.plusDays(1);
        }
    }

    public void validateEditable(YearMonth targetMonth){
        LocalDate deadLine = getDeadLine(targetMonth);
        LocalDate today = LocalDate.now();

        System.out.println("deadLine: " + deadLine);
        System.out.println("todat: " + today);

        if(today.isAfter(deadLine)){
            throw new IllegalArgumentException(targetMonth + "근태 및 급여 관련 데이터의 수정 기한이 지났습니다. (마감일 : " + deadLine + ")");
        }
    }
}
