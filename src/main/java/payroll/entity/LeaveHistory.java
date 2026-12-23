package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;
import payroll.leave.LeaveActionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "leave_history")
@NoArgsConstructor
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

    @Comment("휴가 변경 유형")
    @Enumerated(EnumType.STRING)
    @Column(name = "action_type")
    private LeaveActionType actionType;

    @Comment("변경 전 총 휴가")
    @Column(name = "previous_total_leave")
    private double previousTotalLeave;
    @Comment("변경 후 총 휴가")
    @Column(name = "current_total_leave")
    private double currentTotalLeave;

    @Comment("변경 전 발생 휴가")
    @Column(name = "previous_accrued_leave")
    private double previousAccruedLeave;
    @Comment("변경 후 발생 휴가")
    @Column(name = "current_accrued_leave")
    private double currentAccruedLeave;

    @Comment("변경 전 사용 휴가")
    @Column(name = "previous_used_leave")
    private double previousUsedLeave;
    @Comment("변경 후 사용 휴가")
    @Column(name = "current_used_leave")
    private double currentUsedLeave;

    @Comment("휴가 변경 사유")
    @Column(name = "reason")
    private String reason;

    @Comment("작업자 ID")
    @Column(name = "user_id")
    private String userId;

    @Comment("이력 생성 일시")
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public LeaveHistory(Long empId, int year, int month, LeaveActionType actionType,
                        double previousTotalLeave, double currentTotalLeave,
                        double previousAccruedLeave, double currentAccruedLeave,
                        double previousUsedLeave, double currentUsedLeave,
                        String reason, String userId){

        this.empId = empId;
        this.year = year;
        this.month = month;
        this.actionType = actionType;
        this.previousTotalLeave = previousTotalLeave;
        this.currentTotalLeave = currentTotalLeave;
        this.previousAccruedLeave = previousAccruedLeave;
        this.currentAccruedLeave = currentAccruedLeave;
        this.previousUsedLeave = previousUsedLeave;
        this.currentUsedLeave = currentUsedLeave;
        this.reason = reason;
        this.userId = userId;
    }
}
