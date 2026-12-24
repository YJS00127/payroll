package payroll.salaryHistory.dto;

import lombok.Getter;
import payroll.entity.SalaryHistory;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
public class SalaryHistoryResponseDTO {
    private Long id;
    private String empCode;
    private String empName;
    private String changeType;
    private double previousValue;
    private double newValue;
    private LocalDate effectiveDate;
    private String reason;
    private LocalDateTime updateAt;

    public SalaryHistoryResponseDTO(SalaryHistory salaryHistory,
                                    String empCode, String empName){
        this.id = salaryHistory.getId();
        this.empCode = empCode;
        this.empName = empName;
        this.changeType = salaryHistory.getChangeType();
        this.previousValue = salaryHistory.getPreviousValue();
        this.newValue = salaryHistory.getNewValue();
        this.effectiveDate = salaryHistory.getEffectiveDate();
        this.reason = salaryHistory.getReason();
        this.updateAt = salaryHistory.getUpdateAt();
    }
}
