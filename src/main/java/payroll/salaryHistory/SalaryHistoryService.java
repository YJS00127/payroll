package payroll.salaryHistory;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import payroll.common.dto.ResultDTO;
import payroll.salaryHistory.dto.*;

import java.util.List;

public interface SalaryHistoryService {
    Page<SalaryHistoryResponseDTO> findSalaryHistory(SalaryHistorySearchDTO searchDTO, Pageable pageable);

    SalaryHistoryDetailResponseDTO findSalaryHistoryById(Long id);

    void downloadSalaryHistoryExcel(HttpServletResponse response);

    ResultDTO saveSalaryHistory(SalaryHistoryRequestDTO requestDTO);

    ResultDTO uploadSalaryHistoryExcel(MultipartFile file);

    ResultDTO saveSalaryHistories(SalaryHistoriesRequestDTO requestDTO);
}
