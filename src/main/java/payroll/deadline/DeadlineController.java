package payroll.deadline;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import payroll.common.dto.ResultDTO;
import payroll.common.security.CustomUserDetails;
import payroll.deadline.dto.DeadlineHistoryResponseDTO;
import payroll.deadline.dto.DeadlineHistorySearchDTO;
import payroll.deadline.dto.DeadlineRequestDTO;
import payroll.deadline.dto.DeadlineResponseDTO;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/deadline")
public class DeadlineController {

    private final DeadlineService deadlineService;

    @GetMapping("{year}")
    public ResponseEntity<List<DeadlineResponseDTO>> getDeadline(@PathVariable int year){
        return ResponseEntity.ok(deadlineService.findDeadline(year));
    }

    @PostMapping("/extend-deadline")
    public ResponseEntity<ResultDTO> extendDeadline(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                    @RequestBody DeadlineRequestDTO requestDTO){
        return ResponseEntity.ok(deadlineService.extendDeadline(userDetails, requestDTO));
    }

    @PostMapping("/reconfirm-deadline")
    public ResponseEntity<ResultDTO> reconfirmDeadline(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                       @RequestBody DeadlineRequestDTO requestDTO){
        return ResponseEntity.ok(deadlineService.reconfirmDeadline(userDetails, requestDTO));
    }

    @GetMapping("/history")
    public ResponseEntity<Page<DeadlineHistoryResponseDTO>> getDeadlineHistory(@ModelAttribute DeadlineHistorySearchDTO searchDTO,
                                                                               @PageableDefault(size=10)Pageable pageable){
        return ResponseEntity.ok(deadlineService.findDeadlineHistory(pageable, searchDTO));
    }
}
