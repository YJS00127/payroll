package payroll.insuranceRate.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import payroll.entity.InsuranceRateHistory;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
public class InsuranceRateRequestDTO {
    @NotBlank(message = "공제율 변경 적용연월을 입력해주세요")
    @Pattern(
            regexp = "^(?!0000)[0-9]{4}-(0[1-9]|1[0-2])$",
            message = "올바른 연월을 입력해주세요"
    )
    private String yearMonth;

    @NotNull(message = "국민연금 공제율을 입력해주세요")
    @DecimalMax(value = "99.0", inclusive = false, message = "100 미만으로 입력해주세요")
    @Min(value = 0, message = "국민연금 공제율은 음수가 될 수 없습니다")
    private BigDecimal nationalPensionRate;

    @NotNull(message = "건강보험 공제율을 입력해주세요")
    @DecimalMax(value = "99.0", inclusive = false, message = "100 미만으로 입력해주세요")
    @Min(value = 0, message = "건강보험 공제율은 음수가 될 수 없습니다")
    private BigDecimal healthInsuranceRate;

    @NotNull(message = "노인장기요양 공제율을 입력해주세요")
    @DecimalMax(value = "99.0", inclusive = false, message = "100 미만으로 입력해주세요")
    @Min(value = 0, message = "노인장기요양 공제율은 음수가 될 수 없습니다")
    private BigDecimal longTermCareInsuranceRate;

    @NotNull(message = "고용보험 공제율을 입력해주세요")
    @DecimalMax(value = "99.0", inclusive = false, message = "100 미만으로 입력해주세요")
    @Min(value = 0, message = "고용보험 공제율은 음수가 될 수 없습니다")
    private BigDecimal employmentInsuranceRate;

    @NotNull(message = "주민세 공제율을 입력해주세요")
    @DecimalMax(value = "99.0", inclusive = false, message = "100 미만으로 입력해주세요")
    @Min(value = 0, message = "주민세 공제율은 음수가 될 수 없습니다")
    private BigDecimal localIncomeTaxRate;


    public int getYear(){
        return Integer.parseInt(yearMonth.split("-")[0]);
    }

    public int getMonth(){
        return Integer.parseInt(yearMonth.split("-")[1]);
    }

    public InsuranceRateHistory toEntity(){
        return InsuranceRateHistory.builder()
                .nationalPensionRate(this.nationalPensionRate)
                .healthInsuranceRate(this.healthInsuranceRate)
                .longTermCareInsuranceRate(this.longTermCareInsuranceRate)
                .employmentInsuranceRate(this.employmentInsuranceRate)
                .localIncomeTaxRate(this.localIncomeTaxRate)
                .effectiveDate(LocalDate.of(getYear(), getMonth(), 1))
                .build();
    }
}
