package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import org.hibernate.annotations.Comment;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "leave_history")
public class LeaveHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "leave_history_seq")
    @SequenceGenerator(name = "leave_history_seq", sequenceName = "leave_history_seq", allocationSize = 1)
    private Long id;

    @Column(name = "emp_id")
    private Long empId;

    @Comment("휴가 발생 연도")
    @Column(name = "year")
    private int year;

    @Comment("휴가 발생 월")
    @Column(name = "month")
    private int month;

    @Comment("발생 휴가 일 수")
    @Column(name = "accrued_leave")
    private double accruedLeave;

    @Comment("휴가 발생 사유")
    @Column(name = "accrued_reason")
    private String accruedReason;

    @Comment("휴가 발생시킨 사용자 ID")
    @Column(name = "user_id")
    private String userId;

    @Comment("row 생성일")
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public LeaveHistory(Long empId, int year, int month, double accruedLeave,
                        String accruedReason, String userId){
        this.empId = empId;
        this.year = year;
        this.month = month;
        this.accruedLeave = accruedLeave;
        this.accruedReason = accruedReason;
        this.userId = userId;
    }
}
