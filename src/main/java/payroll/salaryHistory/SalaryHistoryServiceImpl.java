package payroll.salaryHistory;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import payroll.attendance.dto.AttendanceRequestDTO;
import payroll.common.dto.ResultDTO;
import payroll.common.excel.ExcelRow;
import payroll.common.excel.ExcelService;
import payroll.common.excel.ExcelValidator;
import payroll.employee.EmployeeService;
import payroll.entity.Employee;
import payroll.entity.SalaryHistory;
import payroll.repository.EmployeeRepository;
import payroll.repository.SalaryHistoryRepository;
import payroll.salaryHistory.dto.SalaryHistoriesRequestDTO;
import payroll.salaryHistory.dto.SalaryHistoryRequestDTO;
import payroll.salaryHistory.dto.SalaryHistoryResponseDTO;
import payroll.salaryHistory.dto.SalaryHistorySearchDTO;

import java.time.LocalDate;
import java.util.*;

@RequiredArgsConstructor
@Service
public class SalaryHistoryServiceImpl implements SalaryHistoryService {
    private final SalaryHistoryRepository salaryHistoryRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;
    private final ExcelService excelService;
    private final ExcelValidator excelValidator;

    @Override
    public Page<SalaryHistoryResponseDTO> findSalaryHistory(SalaryHistorySearchDTO searchDTO,
                                                            Pageable pageable) {
        Specification<SalaryHistory> spec = createSpec(searchDTO);

        return salaryHistoryRepository.findAll(spec, pageable)
                .map(salaryHistory -> {
                    Employee emp = employeeRepository.findById(salaryHistory.getEmpId())
                            .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

                    String empCode = emp.getCode();
                    String empName = emp.getName();

                    return new SalaryHistoryResponseDTO(salaryHistory, empCode, empName);
                });
    }

    @Override
    public SalaryHistoryResponseDTO findSalaryHistoryById(Long id) {
        SalaryHistory salary = salaryHistoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 급여 기록입니다"));

        Employee emp = employeeRepository.findById(salary.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        return new SalaryHistoryResponseDTO(salary, emp.getCode(), emp.getName());
    }

    @Override
    public void downloadSalaryHistoryExcel(HttpServletResponse response) {
        List<String> headers = List.of("사원코드", "변경될 시급", "변경일", "변경 사유");

        excelService.downloadExcel("급여 변경", headers, response);
    }

    @Override
    @Transactional
    public ResultDTO saveSalaryHistory(SalaryHistoryRequestDTO requestDTO) {

        validateSalaryHistory(requestDTO);

        SalaryHistory salaryHistory = requestDTO.toEntity();

        salaryHistoryRepository.save(salaryHistory);

        employeeService.updateHourlyWage(
                requestDTO.getEmpId(),
                requestDTO.getNewHourlyWage()
        );

        return new ResultDTO("success", "급여 변경 성공");
    }

//    @Override
//    @Transactional
//    public ResultDTO saveSalaryHistory(SalaryHistoryRequestDTO requestDTO) {
//
//        if(Objects.equals(requestDTO.getPreviousHourlyWage(), requestDTO.getNewHourlyWage())){
//            throw new IllegalArgumentException("변경될 급여를 다시 입력해주세요");
//        }
//
//        if(requestDTO.getReason() == null || requestDTO.getReason().isEmpty()){
//            throw new IllegalArgumentException("급여 변경 사유를 입력해주세요");
//        }
//
//        SalaryHistory salaryHistory = requestDTO.toEntity();
//        salaryHistoryRepository.save(salaryHistory);
//
//        employeeService.updateHourlyWage(requestDTO.getEmpId(), requestDTO.getNewHourlyWage());
//        return new ResultDTO("success", "급여 변경 성공");
//    }

    @Override
    @Transactional
    public ResultDTO uploadSalaryHistoryExcel(MultipartFile file) {
        List<String> headers = List.of("사원코드", "변경될 시급", "변경일", "변경 사유");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("변경될 급여 정보가 없습니다");
        }

        Set<Long> empIds = new HashSet<>();

        List<SalaryHistoryRequestDTO> salaries = excelValidator.validateRows(rows, row -> {
            List<String> v = row.getValues();

            Employee emp = employeeRepository.findByCodeAndDeleteYn(v.get(0))
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

            SalaryHistoryRequestDTO dto = new SalaryHistoryRequestDTO();

            dto.setEmpId(emp.getId());
            dto.setPreviousHourlyWage(emp.getHourlyWage());
            dto.setNewHourlyWage(Integer.parseInt(v.get(1)));
            dto.setEffectiveDate(v.get(2));
            dto.setReason(v.get(3));

            excelValidator.validateDTO(dto);

            validateSalaryHistory(dto);

            if (!empIds.add(emp.getId())) {
                throw new IllegalArgumentException("엑셀 내 중복된 사원이 존재합니다");
            }

            return dto;
        });

        salaries.forEach(this::saveSalaryHistory);

        return new ResultDTO("success", rows.size() + "명 급여 변경 완료");
    }

    @Override
    @Transactional
    public ResultDTO saveSalaryHistories(SalaryHistoriesRequestDTO requestDTO) {
        List<Long> ids = requestDTO.getIds();

        List<Employee> employees = employeeRepository.findAllById(ids);

        if (employees.size() != Set.copyOf(ids).size() ||
                employees.stream().anyMatch(emp ->
                        emp.getDeleteYn().equals("Y"))) {
            throw new IllegalArgumentException("존재하지 않는 사원이 포함되어있습니다");
        }

        for (Long id : ids) {
            int previousHourlyWage = employeeRepository.findHourlyWageById(id)
                    .orElseThrow(() -> new EntityNotFoundException("시급이 존재하지 않는 사원입니다"));

            SalaryHistory salaryHistory = requestDTO.toEntity(id, previousHourlyWage);

            salaryHistoryRepository.save(salaryHistory);

            employeeService.updateHourlyWage(id, requestDTO.getHourlyWage());
        }

        return new ResultDTO("success", ids.size() + "명 시급 변경 성공");
    }

    @Override
    @Transactional
    public ResultDTO updateSalaryHistory(Long id, SalaryHistoryRequestDTO requestDTO) {
        SalaryHistory salaryHistory = salaryHistoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 급여 변경 기록입니다"));

        salaryHistory.update(requestDTO);

        return new ResultDTO("success", "급여 변경 내역 수정 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteSalaryHistory(Long id) {
        SalaryHistory salaryHistory = salaryHistoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 급여 변경 기록입니다"));

        salaryHistory.delete();

        return new ResultDTO("success", "급여 변경 기록 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO delSelectedSalaryHistory(List<Long> ids) {
        List<SalaryHistory> salaryHistories = salaryHistoryRepository.findAllById(ids);

        if (salaryHistories.size() != Set.copyOf(ids).size() ||
                salaryHistories.stream().anyMatch(salary ->
                        salary.getDeleteYn().equals("Y"))) {
            throw new IllegalArgumentException("존재하지 않는 급여 기록이 포함되어있습니다");
        }

        salaryHistories.forEach(SalaryHistory::delete);

        return new ResultDTO("success", "급여 변경 기록 " + ids.size() + "건 삭제 성공");
    }


    private Specification<SalaryHistory> createSpec(SalaryHistorySearchDTO searchDTO) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Employee> emp = subquery.from(Employee.class);

            subquery.select(emp.get("id"))
                    .where(cb.equal(emp.get("deleteYn"), "N"));

            predicates.add(root.get("empId").in(subquery));

            predicates.add(cb.equal(root.get("deleteYn"), "N"));

            if (StringUtils.hasText(searchDTO.getKeyword())) {
                String keyword = "%" + searchDTO.getKeyword().trim() + "%";

                List<Long> empIds = employeeRepository.findIdsByNameOrCode(keyword);

                predicates.add(root.get("empId").in(empIds));
            }

            if (searchDTO.getYear() != null) {
                predicates.add(cb.equal(cb.function("YEAR", Integer.class, root.get("effectiveDate")), searchDTO.getYear()));
            }

            if (searchDTO.getMonth() != null) {
                predicates.add(cb.equal(cb.function("MONTH", Integer.class, root.get("effectiveDate")), searchDTO.getMonth()));
            }

            query.orderBy(
                    cb.desc(root.get("updateAt")),
                    cb.asc(root.get("empId")));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void validateSalaryHistory(SalaryHistoryRequestDTO requestDTO) {

        if (Objects.equals(requestDTO.getPreviousHourlyWage(), requestDTO.getNewHourlyWage())) {
            throw new IllegalArgumentException("변경될 급여를 다시 입력해주세요");
        }

        if (requestDTO.getReason() == null || requestDTO.getReason().isEmpty()) {
            throw new IllegalArgumentException("급여 변경 사유를 입력해주세요");
        }
    }
}
