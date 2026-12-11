package payroll.payroll.dto;

import lombok.Getter;
import payroll.entity.Employee;
import payroll.entity.InsuranceRateHistory;
import payroll.entity.WorkHistory;

import java.time.LocalDate;

@Getter
public class PayslipPDFResponseDTO {

    private PayrollResponseDTO payroll;

    private Long empId;
    private LocalDate empBirth;
    private String deptName;
    private String empRank;
    private String empGender;
    private boolean isRetirement;

    private double workDays;
    private double weeklyHolidayDays;
    private double totalWorkHour;
    private double weeklyHolidayHour;
    private double deductionHour;
    private int mealAllowance;

    private String nationalPensionRate;
    private String healthInsuranceRate;
    private String longTermCareInsuranceRate;
    private String employmentInsuranceRate;
    private String localIncomeTaxRate;

    private int pensionBase;
    private int healthBase;

    public PayslipPDFResponseDTO(PayrollResponseDTO payroll, Employee emp, WorkHistory workHistory, InsuranceRateHistory insuranceRateHistory, String deptName,
                                 int pensionBase, int healthBase, boolean isRetirement){
        this.payroll = payroll;
        this.empId = emp.getId();
        this.empBirth = emp.getBirth();
        this.deptName = deptName;
        this.empRank = emp.getRank();
        this.empGender = emp.getGender();
        this.isRetirement = isRetirement;
        this.workDays = workHistory.getWorkDays();
        this.weeklyHolidayDays = workHistory.getWeeklyHolidayDays();
        this.totalWorkHour= (double) workHistory.getTotalWorkMinutes()/60;
        this.weeklyHolidayHour = (double) (workHistory.getWeeklyHolidayDays() * emp.getContractDailyWorkMinutes())/60;
        this.deductionHour = (double) workHistory.getDeductionMinutes()/60;
        this.mealAllowance = (int) (workDays * payroll.getDailyMealAllowance());
        this.nationalPensionRate = insuranceRateHistory.getNationalPensionRate().stripTrailingZeros().toPlainString();
        this.healthInsuranceRate = insuranceRateHistory.getHealthInsuranceRate().stripTrailingZeros().toPlainString();
        this.longTermCareInsuranceRate = insuranceRateHistory.getLongTermCareInsuranceRate().stripTrailingZeros().toPlainString();
        this.employmentInsuranceRate = insuranceRateHistory.getEmploymentInsuranceRate().stripTrailingZeros().toPlainString();
        this.localIncomeTaxRate = insuranceRateHistory.getLocalIncomeTaxRate().stripTrailingZeros().toPlainString();
        this.pensionBase = pensionBase;
        this.healthBase = healthBase;
    }
}
