package payroll.salaryHistory.dto;

import payroll.entity.Employee;

public class SalaryHistoryDetailResponseDTO {
    private String empCode;
    private String empName;
    private double previousHourlyWage;
    private double previousContractDailyWorkHour;

    public SalaryHistoryDetailResponseDTO(Employee emp){
        this.empCode = emp.getCode();
        this.empName = emp.getName();
        this.previousHourlyWage = emp.getHourlyWage();
        this.previousContractDailyWorkHour = emp.getContractDailyWorkMinutes();
    }
}
