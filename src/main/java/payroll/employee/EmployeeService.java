package payroll.employee;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import payroll.common.dto.ResultDTO;
import payroll.employee.dto.*;

import java.time.LocalDate;
import java.util.List;

public interface EmployeeService {
    Page<EmpResponseDTO> findAllEmp(EmpSearchDTO searchDTO, Pageable pageable);

    EmpDetailResponseDTO findEmpById(Long id);

    void downloadEmpExcel(HttpServletResponse response);

    ResultDTO saveEmp(EmpRequestDTO requestDTO);

    ResultDTO uploadEmpExcel(MultipartFile file);

    ResultDTO updateEmp(Long id, EmpUpdateRequestDTO requestDTO);

    void updateHourlyWage(Long id, int hourlyWage);

    void updateContractDailyWorkMinutes(Long id, int contractDailyWorkMinutes);

    ResultDTO retirementEmp(Long id, LocalDate retirementDate);

    ResultDTO cancelRetirement(Long id);

    ResultDTO delSelectedEmp(List<Long> id);
}
