package payroll.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "deadline_history")
@NoArgsConstructor
public class Deadline {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "deadline_history_seq")
    @SequenceGenerator(name = "deadline_history_seq", sequenceName = "deadline_history_seq")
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

    @Comment("처리 여부")
    @Column(name = "reopen_yn")
    private String reopenYn;

    @Comment("처리 일시")
    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
