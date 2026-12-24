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
import payroll.common.deadLine.PayrollDeadline;
import payroll.common.dto.ResultDTO;
import payroll.common.excel.ExcelRow;
import payroll.common.excel.ExcelService;
import payroll.common.excel.ExcelValidator;
import payroll.employee.EmployeeService;
import payroll.entity.Employee;
import payroll.entity.SalaryHistory;
import payroll.repository.EmployeeRepository;
import payroll.repository.SalaryHistoryRepository;
import payroll.salaryHistory.dto.*;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.*;

@RequiredArgsConstructor
@Service
public class SalaryHistoryServiceImpl implements SalaryHistoryService {
    private final SalaryHistoryRepository salaryHistoryRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;
    private final ExcelService excelService;
    private final ExcelValidator excelValidator;
    private final PayrollDeadline payrollDeadline;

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
    public SalaryHistoryDetailResponseDTO findSalaryHistoryById(Long id) {
        SalaryHistory salary = salaryHistoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 급여 기록입니다"));

        Employee emp = employeeRepository.findById(salary.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        return new SalaryHistoryDetailResponseDTO(emp);
    }

    @Override
    public void downloadSalaryHistoryExcel(HttpServletResponse response) {
        List<String> headers = List.of("사원코드", "변경 종류(시급, 소정근로시간)", "변경 값", "변경 적용일", "변경 사유");

        excelService.downloadExcel("급여 변경", headers, response);
    }

    @Override
    @Transactional
    public ResultDTO saveSalaryHistory(SalaryHistoryRequestDTO requestDTO) {
        Employee emp = employeeRepository.findByIdAndDeleteYn(requestDTO.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        validateSalaryHistory(requestDTO, emp);

        saveValidatedSalaryHistory(requestDTO);

        return new ResultDTO("success", requestDTO.getChangeType() + " 변경 성공");
    }

    @Override
    @Transactional
    public ResultDTO uploadSalaryHistoryExcel(MultipartFile file) {
        List<String> headers = List.of("사원코드", "변경 종류(시급, 소정근로시간)", "변경 값", "변경 적용일", "변경 사유");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("변경될 급여 정보가 없습니다");
        }

        Set<String> changeKeys = new HashSet<>();

        List<SalaryHistoryRequestDTO> salaries = excelValidator.validateRows(rows, row -> {
            List<String> v = row.getValues();

            Employee emp = employeeRepository.findByCodeAndDeleteYn(v.get(0))
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

            SalaryHistoryRequestDTO dto = new SalaryHistoryRequestDTO();

            dto.setEmpId(emp.getId());
            dto.setChangeType(v.get(1));

            switch (v.get(1)) {
                case "시급" -> dto.setNewValue(Integer.parseInt(v.get(2)));

                case "소정근로시간" -> {
                    try {
                        dto.setNewValue(new BigDecimal(v.get(2)).multiply(BigDecimal.valueOf(60)).intValue());
                    } catch (ArithmeticException e) {
                        throw new IllegalArgumentException("소정근로시간 입력값을 확인해주세요");
                    }
                }
                default -> throw new IllegalArgumentException("올바른 변경 종류를 입력해주세요");
            }

            dto.setEffectiveDate(v.get(3));
            dto.setReason(v.get(4));

            excelValidator.validateDTO(dto);

            validateSalaryHistory(dto, emp);

            String changeKey = emp.getId() + ":" + dto.getChangeType();

            if (!changeKeys.add(changeKey)) {
                throw new IllegalArgumentException("동일 사원의 중복된 변경 항목이 존재합니다");
            }

            return dto;
        });

        salaries.forEach(this::saveValidatedSalaryHistory);

        return new ResultDTO("success", rows.size() + "건 급여 및 소정근로시간 변경 완료");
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

        payrollDeadline.validateEditable(YearMonth.from(requestDTO.getEffectiveDate()));

        for (Employee emp : employees) {
            Long empId = emp.getId();

            int previousValue = requestDTO.getChangeType().equals("시급") ? emp.getHourlyWage() : emp.getContractDailyWorkMinutes();

            if (Objects.equals(previousValue, requestDTO.getNewValue())) {
                throw new IllegalArgumentException(emp.getName() + " 사원의 변경할 " + requestDTO.getChangeType() + "을 다시 입력해주세요");
            }

            SalaryHistory salaryHistory = requestDTO.toEntity(empId, previousValue);

            salaryHistoryRepository.save(salaryHistory);

            if (requestDTO.getChangeType().equals("시급")) {
                employeeService.updateHourlyWage(empId, requestDTO.getNewValue());
            } else {
                employeeService.updateContractDailyWorkMinutes(empId, requestDTO.getNewValue());
            }
        }

        return new ResultDTO("success", employees.size() + "명 급여 변경 성공");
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

            if(StringUtils.hasText(searchDTO.getChangeType())){
                predicates.add(cb.equal(root.get("changeType"), searchDTO.getChangeType()));
            }

            query.orderBy(
                    cb.desc(root.get("updateAt")),
                    cb.asc(root.get("empId")));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void validateSalaryHistory(SalaryHistoryRequestDTO requestDTO, Employee emp) {

        int previousValue = switch (requestDTO.getChangeType()) {
            case "시급" -> emp.getHourlyWage();
            case "소정근로시간" -> emp.getContractDailyWorkMinutes();
            default -> throw new IllegalArgumentException("올바른 변경 종류를 선택해주세요");
        };

        requestDTO.setPreviousValue(previousValue);

        if (Objects.equals(previousValue, requestDTO.getNewValue())) {
            throw new IllegalArgumentException(
                    "변경될 " + requestDTO.getChangeType() + "을 다시 입력해주세요");
        }

        payrollDeadline.validateEditable(
                YearMonth.from(requestDTO.getEffectiveDate()));
    }

    private void saveValidatedSalaryHistory(SalaryHistoryRequestDTO requestDTO) {
        SalaryHistory salaryHistory = requestDTO.toEntity();

        salaryHistoryRepository.save(salaryHistory);

        switch (requestDTO.getChangeType()) {
            case "시급" -> employeeService.updateHourlyWage(
                    requestDTO.getEmpId(),
                    requestDTO.getNewValue());

            case "소정근로시간" -> employeeService.updateContractDailyWorkMinutes(
                    requestDTO.getEmpId(),
                    requestDTO.getNewValue());

            default -> throw new IllegalArgumentException(
                    "올바른 변경 종류를 선택해주세요");
        }
    }
}
