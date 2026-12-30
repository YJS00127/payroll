package payroll.leave;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import payroll.common.dto.ResultDTO;
import payroll.common.security.CustomUserDetails;
import payroll.entity.LeaveUsageAttachment;
import payroll.leave.dto.*;

public interface LeaveService {
    Page<LeaveResponseDTO> findLeaveAll(LeaveSearchDTO searchDTO, Pageable pageable);

    LeaveResponseDTO findLeaveById(Long id);

    void downloadLeaveRecordExcel(String type, String yearMonth, HttpServletResponse response);

    ResultDTO saveLeave(LeaveRequestDTO requestDTO, CustomUserDetails userDetails);

    ResultDTO uploadLeaveRecordExcel(MultipartFile file, String type, CustomUserDetails userDetails);

    ResultDTO updateLeave(Long id, LeaveUpdateRequestDTO requestDTO, CustomUserDetails userDetails);

    ResultDTO deleteLeave(Long id, String reason, CustomUserDetails userDetails);

    ResultDTO deleteSelectedLeave(LeaveDeleteRequestDTO requestDTO, CustomUserDetails userDetails);
}
