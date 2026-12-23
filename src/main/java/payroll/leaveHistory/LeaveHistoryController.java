package payroll.leaveHistory;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import payroll.leaveHistory.dto.LeaveHistoryResponseDTO;
import payroll.leaveHistory.dto.LeaveHistorySearchDTO;

@RestController
@RequestMapping("/api/leave-history")
@RequiredArgsConstructor
public class LeaveHistoryController {
    private final LeaveHistoryService leaveHistoryService;

    @GetMapping
    public ResponseEntity<Page<LeaveHistoryResponseDTO>> getLeaveHistory(@ModelAttribute LeaveHistorySearchDTO searchDTO,
                                                                         @PageableDefault(size=10)Pageable pageable){
        return ResponseEntity.ok(leaveHistoryService.findLeaveHistory(searchDTO, pageable));
    }
}
