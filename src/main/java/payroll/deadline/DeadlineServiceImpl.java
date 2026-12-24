package payroll.deadline;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import payroll.deadline.dto.DeadlineResponseDTO;
import payroll.repository.DeadlineRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DeadlineServiceImpl implements DeadlineService{

    private final DeadlineRepository deadlineRepository;

    @Override
    public List<DeadlineResponseDTO> findDeadline(int year) {
        return deadlineRepository.findAllByYear(year)
                .stream()
                .map(DeadlineResponseDTO::new)
                .toList();
    }
}
