package payroll.employee.dto;

import lombok.Getter;
import payroll.entity.Employee;

import java.time.LocalDate;

@Getter
public class EmpDetailResponseDTO {
    private Long id;
    private String name;
    private String code;
    private String deptCode;
    private String deptName;
    private LocalDate birth;
    private String rank;
    private String gender;
    private LocalDate joiningDate;
    private int hourlyWage;
    private int initialMonthlyIncome;
    private int contractDailyWorkMinutes;
    private LocalDate retirementDate;

    public EmpDetailResponseDTO(Employee employee, String deptCode, String deptName){
        this.id = employee.getId();
        this.name = employee.getName();
        this.code = employee.getCode();
        this.deptCode = deptCode;
        this.deptName = deptName;
        this.birth = employee.getBirth();
        this.rank = employee.getRank();
        this.gender = employee.getGender();
        this.joiningDate = employee.getJoiningDate();
        this.hourlyWage = employee.getHourlyWage();
        this.initialMonthlyIncome = employee.getInitialMonthlyIncome();
        this.contractDailyWorkMinutes = employee.getContractDailyWorkMinutes();
        this.retirementDate = employee.getRetirementDate();
    }
}
