package payroll.workHistory;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import payroll.workHistory.dto.WorkResponseDTO;
import payroll.workHistory.dto.WorkSearchDTO;

@RestController
@RequestMapping("/api/work")
@RequiredArgsConstructor
public class WorkController {

    private final WorkService workService;

    @GetMapping
    public ResponseEntity<Page<WorkResponseDTO>> findWorkAll(@ModelAttribute WorkSearchDTO searchDTO,
                                                             @PageableDefault(size=10) Pageable pageable){
        return ResponseEntity.ok(workService.findWork(searchDTO, pageable));
    }
}
