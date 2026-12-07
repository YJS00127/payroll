package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "user_history")
@NoArgsConstructor
public class UserHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_history_seq")
    @SequenceGenerator(name = "user_history_seq", sequenceName = "user_history_seq", allocationSize = 1)
    private Long id;

    @Comment("변경 대상 ID")
    @Column(name = "user_id")
    private String userId;

    @Comment("변경 수행자 ID")
    @Column(name = "modified_by")
    private String modifiedBy;

    @Comment("변경 유형")
    @Column(name = "change_type")
    private String changeType;

    @Comment("변경 전 값")
    @Column(name = "previous_value")
    private String previousValue;

    @Comment("변경 후 값")
    @Column(name = "new_value")
    private String newValue;

    @Comment("변경일시")
    @Column(name = "modified_at", insertable = false)
    private LocalDateTime modifiedAt;

    @Builder
    public UserHistory(String userId, String modifiedBy, String changeType,
                       String previousValue, String newValue) {
        this.userId = userId;
        this.modifiedBy = modifiedBy;
        this.changeType = changeType;
        this.previousValue = previousValue;
        this.newValue = newValue;
    }

}
