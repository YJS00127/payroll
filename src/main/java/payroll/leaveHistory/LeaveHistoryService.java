package payroll.leaveHistory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import payroll.leaveHistory.dto.LeaveHistoryResponseDTO;
import payroll.leaveHistory.dto.LeaveHistorySearchDTO;

public interface LeaveHistoryService {
    Page<LeaveHistoryResponseDTO> findLeaveHistory(Pageable pageable, LeaveHistorySearchDTO searchDTO);
}
