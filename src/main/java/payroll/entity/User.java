package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;
import payroll.user.UserRole;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name="user")
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_seq")
    @SequenceGenerator(name = "user_seq", sequenceName = "user_seq", allocationSize = 1)
    private Long id;

    @Comment("사용자 이름")
    @Column(name = "user_name")
    private String userName;

    @Comment("사용자 id")
    @Column(name = "user_id")
    private String userId;

    @Comment("사용자 pw")
    @Column(name = "password")
    private String password;

    @Comment("로그인 연속 실패 횟수")
    @Column(name = "login_fail_count")
    private int loginFailCount;

    @Comment("계정 잠금 해제 시각")
    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Comment("마지막 로그인 시각")
    @Column(name = "last_login_at", insertable = false)
    private LocalDateTime lastLoginAt;

    @Comment("생성일")
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Comment("수정일")
    @Column(name = "updated_at", insertable = false)
    private LocalDateTime updatedAt;

    @Comment("권한")
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private UserRole role;

    @Comment("삭제 여부")
    @Column(name = "delete_yn", insertable = false)
    private String deleteYn;

    @Builder
    public User(String userName, String userId, String password, UserRole role){
        this.userName = userName;
        this.userId = userId;
        this.password = password;
        this.role = role;
    }

    public void update(String userName, String userId, String password, UserRole role){
        this.userName = userName;
        this.userId = userId;
        this.password = password;
        this.role = role;
    }

    public void delete(){
        this.deleteYn = "Y";
    }

    public void resetPw(String password){
        this.password = password;
    }

    public void loginSuccess(){
        this.loginFailCount = 0;
        this.lockedUntil = null;
        this.lastLoginAt = LocalDateTime.now();
    }

    public void loginFailure() {
        this.loginFailCount++;

        if (this.loginFailCount == 5) {
            this.lockedUntil = LocalDateTime.now().plusMinutes(5);

        } else if (this.loginFailCount == 10) {
            this.lockedUntil = LocalDateTime.now().plusMinutes(10);

        } else if (this.loginFailCount >= 15) {
            this.lockedUntil = null;
        }
    }

    public boolean isLocked() {
        return this.loginFailCount >= 15
                || (this.lockedUntil != null
                && this.lockedUntil.isAfter(LocalDateTime.now()));
    }

    public void unlockedAccount() {
        this.loginFailCount = 0;
        this.lockedUntil = null;
    }

    public void updateUserName(String userName){
        this.userName = userName;
    }

    public void updatePassword(String password){
        this.password = password;
    }

}
