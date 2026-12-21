package payroll.leave;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import payroll.common.dto.ResultDTO;
import payroll.common.security.CustomUserDetails;
import payroll.leave.dto.LeaveRequestDTO;
import payroll.leave.dto.LeaveResponseDTO;
import payroll.leave.dto.LeaveSearchDTO;
import payroll.leave.dto.LeaveUpdateRequestDTO;

import java.util.List;

public interface LeaveService {
    Page<LeaveResponseDTO> findLeaveAll(LeaveSearchDTO searchDTO, Pageable pageable);

    LeaveResponseDTO findLeaveById(Long id);

    void downloadLeaveRecordExcel(String type, String yearMonth, HttpServletResponse response);

    ResultDTO saveLeave(LeaveRequestDTO requestDTO, CustomUserDetails userDetails);

    ResultDTO uploadLeaveRecordExcel(MultipartFile file, String type);

    ResultDTO updateLeave(Long id, LeaveUpdateRequestDTO requestDTO);

    ResultDTO deleteLeave(Long id);

    ResultDTO deleteSelectedLeave(List<Long> ids);
}
