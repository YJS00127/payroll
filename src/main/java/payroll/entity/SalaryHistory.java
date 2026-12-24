package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;
import payroll.salaryHistory.dto.SalaryHistoryRequestDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "salary_history")
@NoArgsConstructor
public class SalaryHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "salary_history_seq")
    @SequenceGenerator(name = "salary_history_seq", sequenceName = "salary_history_seq", allocationSize = 1)
    private Long id;

    @Column(name = "emp_id")
    private Long empId;

    @Comment("변경 종류")
    @Column(name = "change_type")
    private String changeType;

    @Comment("변경 전 값")
    @Column(name = "previous_value")
    private int previousValue;

    @Comment("변경 후 값")
    @Column(name = "new_value")
    private int newValue;

    @Comment("변경 적용일")
    @Column(name = "effective_date")
    private LocalDate effectiveDate;

    @Comment("변경 사유")
    @Column(name = "reason")
    private String reason;

    @Comment("수정일")
    @Column(name = "update_at", insertable = false, updatable = false)
    private LocalDateTime updateAt;

    @Comment("삭제 여부")
    @Column(name = "delete_yn", insertable = false)
    private String deleteYn;

    @Builder
    public SalaryHistory(Long empId, String changeType, int previousValue, int newValue, LocalDate effectiveDate, String reason){
        this.empId = empId;
        this.changeType = changeType;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.effectiveDate = effectiveDate;
        this.reason = reason;
    }

    public void update(SalaryHistoryRequestDTO requestDTO){
        this.newValue = requestDTO.getNewValue();
        this.effectiveDate = requestDTO.getEffectiveDate();
        this.reason = requestDTO.getReason();
    }

    public void delete(){
        this.deleteYn = "Y";
    }
}
