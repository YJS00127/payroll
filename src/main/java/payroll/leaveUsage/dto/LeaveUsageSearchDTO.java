package payroll.leaveUsage.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class LeaveUsageSearchDTO {
    private String keyword;
    private LocalDate startDate;
    private LocalDate endDate;
}
