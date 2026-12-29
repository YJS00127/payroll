package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "deadline_history")
@NoArgsConstructor
public class Deadline {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "deadline_history_seq")
    @SequenceGenerator(name = "deadline_history_seq", sequenceName = "deadline_history_seq", allocationSize = 1)
    private Long id;

    @Comment("마감 연도")
    @Column(name = "year")
    private int year;

    @Comment("마감 월")
    @Column(name = "month")
    private int month;

    @Comment("처리 계정")
    @Column(name = "user_id")
    private String userId;

    @Comment("처리 사유")
    @Column(name = "reason")
    private String reason;

    @Comment("변경 전 마감 기한")
    @Column(name = "before_deadline")
    private LocalDate beforeDeadline;

    @Comment("변경 후 마감 기한")
    @Column(name = "after_deadline")
    private LocalDate afterDeadline;

    @Comment("처리 일시")
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public Deadline(int year, int month, String userId, String reason,
                    LocalDate beforeDeadline, LocalDate afterDeadline){
        this.year = year;
        this.month = month;
        this.userId = userId;
        this.reason = reason;
        this.beforeDeadline = beforeDeadline;
        this.afterDeadline = afterDeadline;
    }
}
