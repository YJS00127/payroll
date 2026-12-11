package payroll.salaryHistory;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import payroll.common.dto.ResultDTO;
import payroll.salaryHistory.dto.SalaryHistoriesRequestDTO;
import payroll.salaryHistory.dto.SalaryHistoryRequestDTO;
import payroll.salaryHistory.dto.SalaryHistoryResponseDTO;
import payroll.salaryHistory.dto.SalaryHistorySearchDTO;

import java.util.List;

public interface SalaryHistoryService {
    Page<SalaryHistoryResponseDTO> findSalaryHistory(SalaryHistorySearchDTO searchDTO, Pageable pageable);

    SalaryHistoryResponseDTO findSalaryHistoryById(Long id);

    void downloadSalaryHistoryExcel(HttpServletResponse response);

    ResultDTO saveSalaryHistory(SalaryHistoryRequestDTO requestDTO);

    ResultDTO uploadSalaryHistoryExcel(MultipartFile file);

    ResultDTO updateSalaryHistory(Long id, SalaryHistoryRequestDTO requestDTO);

    ResultDTO saveSalaryHistories(SalaryHistoriesRequestDTO requestDTO);

    ResultDTO deleteSalaryHistory(Long id);

    ResultDTO delSelectedSalaryHistory(List<Long> ids);
}
