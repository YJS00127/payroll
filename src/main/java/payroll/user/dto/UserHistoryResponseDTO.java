package payroll.user.dto;

import lombok.Getter;
import payroll.entity.UserHistory;

import java.time.LocalDateTime;

@Getter
public class UserHistoryResponseDTO {
    private String userId;
    private String modifiedBy;
    private String changeType;
    private String previousValue;
    private String newValue;
    private LocalDateTime modifiedAt;

    public UserHistoryResponseDTO(UserHistory userHistory){
        this.userId = userHistory.getUserId();
        this.modifiedBy = userHistory.getModifiedBy();
        this.changeType = userHistory.getChangeType();
        this.previousValue = userHistory.getPreviousValue();
        this.newValue = userHistory.getNewValue();
        this.modifiedAt = userHistory.getModifiedAt();
    }
}
