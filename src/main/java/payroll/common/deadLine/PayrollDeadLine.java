package payroll.common.deadline;

import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import payroll.entity.Deadline;
import payroll.holiday.HolidayService;
import payroll.repository.DeadlineRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;

@Component
@RequiredArgsConstructor
public class PayrollDeadline {
    private final HolidayService holidayService;
    private final DeadlineRepository deadlineRepository;
    private final Environment environment;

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

    public String getStatus(LocalDate deadlineDate, Deadline deadline){
        LocalDate today = LocalDate.now();

        if(deadline == null){
            return today.isAfter(deadlineDate) ? "마감" : "집계 중";
        }

        if (!deadline.getAfterDeadline().isAfter(deadline.getBeforeDeadline())) {
            return "마감";
        }

        return today.isAfter(deadline.getAfterDeadline()) ? "마감" : "마감 연장";
    }

    public void validateEditable(YearMonth targetMonth){
        Deadline deadline = deadlineRepository.findFirstDeadlineByYearMonth(targetMonth.getYear(), targetMonth.getMonthValue())
                .orElse(null);

        LocalDate deadlineDate = getDeadLine(targetMonth);


        if(getStatus(deadlineDate, deadline).equals("마감")){
            throw new IllegalArgumentException(targetMonth + " 근태 및 급여 관련 데이터의 수정 기한이 지났습니다");
        }
    }

    public LocalDate getPaymentDate(YearMonth targetMonth) {

        int paymentDay = environment.getRequiredProperty("payroll.payment-day", Integer.class);
        
        LocalDate paymentDate = targetMonth.plusMonths(1).atDay(paymentDay);

        while (paymentDate.getDayOfWeek() == DayOfWeek.SATURDAY
                || paymentDate.getDayOfWeek() == DayOfWeek.SUNDAY
                || holidayService.isHoliday(paymentDate)) {

            paymentDate = paymentDate.minusDays(1);
        }

        return paymentDate;
    }
}
