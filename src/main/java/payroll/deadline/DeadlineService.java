package payroll.deadline;

import payroll.deadline.dto.DeadlineResponseDTO;

import java.util.List;

public interface DeadlineService {
    List<DeadlineResponseDTO> findDeadline(int year);
}
