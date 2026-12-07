package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "login_history")
@NoArgsConstructor
public class LoginHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "login_history_seq")
    @SequenceGenerator(name = "login_history_seq", sequenceName = "login_history_seq", allocationSize = 1)
    private Long id;

    @Comment("사용자 아이디")
    @Column(name = "user_id")
    private String userId;

    @Comment("로그인 결과")
    @Column(name = "login_result")
    private String loginResult;

    @Comment("실패 사유")
    @Column(name = "fail_reason")
    private String failReason;

    @Comment("로그인 시도 시각")
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Builder
    public LoginHistory(String userId, String loginResult,
                        String failReason, LocalDateTime createdAt) {
        this.userId = userId;
        this.loginResult = loginResult;
        this.failReason = failReason;
        this.createdAt = createdAt;
    }
}
