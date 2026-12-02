package payroll.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;

import java.time.LocalDateTime;

@Entity
@Table(name = "login_history")
public class LoginHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "login_history_seq")
    @SequenceGenerator(name = "login_history_seq", sequenceName = "login_history_seq", allocationSize = 1)
    private Long id;

    @Comment("사용자 row id")
    @Column(name = "user_id")
    private Long userId;

    @Comment("로그인 시도된 사용자 아이디")
    @Column(name = "attempted_user_id")
    private Long attemptedUserId;

    @Comment("로그인 결과")
    @Column(name = "login_result")
    private String loginResult;

    @Comment("실패 이유")
    @Column(name = "fail_reason")
    private String failReason;

    @Comment("attemptedAt")
    @Column(name = "실패 시각")
    private LocalDateTime attemptedAt;
}
