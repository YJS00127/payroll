package payroll.leave.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class LeaveDeleteRequestDTO {
    private List<Long> ids;
    private String reason;
}
