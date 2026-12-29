package payroll.deadline;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import payroll.common.dto.ResultDTO;
import payroll.common.security.CustomUserDetails;
import payroll.deadline.dto.DeadlineHistoryResponseDTO;
import payroll.deadline.dto.DeadlineHistorySearchDTO;
import payroll.deadline.dto.DeadlineRequestDTO;
import payroll.deadline.dto.DeadlineResponseDTO;

import java.util.List;

public interface DeadlineService {
    List<DeadlineResponseDTO> findDeadline(int year);

    ResultDTO extendDeadline(CustomUserDetails userDetails, DeadlineRequestDTO requestDTO);

    ResultDTO reconfirmDeadline(CustomUserDetails userDetails, DeadlineRequestDTO requestDTO);

    Page<DeadlineHistoryResponseDTO> findDeadlineHistory(Pageable pageable, DeadlineHistorySearchDTO searchDTO);
}
