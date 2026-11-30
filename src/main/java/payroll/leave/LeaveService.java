package payroll.leave;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import payroll.common.dto.ResultDTO;
import payroll.leave.dto.LeaveRequestDTO;
import payroll.leave.dto.LeaveResponseDTO;
import payroll.leave.dto.LeaveSearchDTO;
import payroll.leave.dto.LeaveUpdateRequestDTO;

import java.io.IOException;
import java.util.List;

public interface LeaveService {
    Page<LeaveResponseDTO> findLeaveAll(LeaveSearchDTO searchDTO, Pageable pageable);

    LeaveResponseDTO findLeaveById(Long id);

    void downloadLeaveRecordExcel(HttpServletResponse response) throws IOException;

    ResultDTO saveLeave(LeaveRequestDTO requestDTO);

    ResultDTO uploadLeaveRecordExcel(MultipartFile file) throws IOException;

    ResultDTO updateLeave(Long id, LeaveUpdateRequestDTO requestDTO);

    ResultDTO deleteLeave(Long id);

    ResultDTO deleteSelectedLeave(List<Long> ids);
}
