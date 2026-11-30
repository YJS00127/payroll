package payroll.workHistory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import payroll.entity.AttendanceRecord;
import payroll.workHistory.dto.WorkResponseDTO;
import payroll.workHistory.dto.WorkSearchDTO;

public interface WorkService {
    Page<WorkResponseDTO> findWork(WorkSearchDTO searchDTO, Pageable pageable);

    void autoSaveWork(AttendanceRecord attendanceRecord);

    void autoUpdateWorkHistory(Long empId, int year, int month);
}
