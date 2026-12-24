package payroll.employee;

import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import payroll.employee.dto.*;
import payroll.entity.*;
import payroll.repository.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService{

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final SalaryHistoryRepository salaryHistoryRepository;
    private final ExcelService excelService;
    private final ExcelValidator excelValidator;
    private final PayrollDeadline payrollDeadline;

    @Override
    public Page<EmpResponseDTO> findAllEmp(EmpSearchDTO searchDTO, Pageable pageable){
        Specification<Employee> spec = createSpec(searchDTO);

        return employeeRepository.findAll(spec, pageable)
                .map(employee -> {
                    String deptName = departmentRepository.findNameById(employee.getDeptId());

                    return new EmpResponseDTO(employee, deptName);
                });
    }

    @Override
    public EmpDetailResponseDTO findEmpById(Long id) {
        Employee emp =  employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        Department dept = departmentRepository.findById(emp.getDeptId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 부서입니다"));

        String deptCode = dept.getCode();
        String deptName = dept.getName();

        return new EmpDetailResponseDTO(emp, deptCode, deptName);
    }

    @Override
    @Transactional
    public void downloadEmpExcel(HttpServletResponse response){
        List<String> headers = List.of(
                "이름", "부서코드", "직급", "입사일", "생년월일",
                "성별", "시급", "월평균 급여", "소정근로시간");

        excelService.downloadExcel("사원등록", headers, response);
    }

    @Override
    @Transactional
    public ResultDTO saveEmp(EmpRequestDTO requestDTO) {

        Employee emp = createEmp(requestDTO, new HashMap<>());

        employeeRepository.save(emp);

        return new ResultDTO("success", "사원 등록 성공");
    }

    @Override
    @Transactional
    public ResultDTO uploadEmpExcel(MultipartFile file){
        List<String> headers = List.of(
                "이름", "부서코드", "직급", "입사일", "생년월일",
                "성별", "시급", "월평균 급여", "소정근로시간");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("등록할 사원 정보가 없습니다");
        }

        Map<String, Integer> lastSequences = new HashMap<>();

        List<Employee> employees = excelValidator.validateRows(rows, row -> {
            List<String> v = row.getValues();

            EmpRequestDTO dto = new EmpRequestDTO();

            dto.setName(v.get(0));
            dto.setDeptCode(v.get(1));
            dto.setRank(v.get(2));
            dto.setJoiningDate((v.get(3)));
            dto.setBirth((v.get(4)));
            dto.setGender(v.get(5));
            dto.setHourlyWage(Integer.parseInt(v.get(6)));
            dto.setInitialMonthlyIncome(Integer.parseInt(v.get(7)));
            dto.setContractDailyWorkMinutes(Integer.parseInt(v.get(8)));

            excelValidator.validateDTO(dto);

            return createEmp(dto, lastSequences);
        });

        return new ResultDTO("success", "사원 " + employees.size() + "명 등록 성공");
    }

    @Override
    @Transactional
    public ResultDTO updateEmp(Long id, EmpUpdateRequestDTO requestDTO){
        Long deptId = departmentRepository.findIdByCodeAndDeleteYn(requestDTO.getDeptCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 부서입니다"));

        Employee emp = employeeRepository.findByIdAndDeleteYn(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        emp.update(requestDTO, deptId);

        return new ResultDTO("success", "사원 수정 성공");
    }

    @Override
    @Transactional
    public void updateHourlyWage(Long id, int hourlyWage){
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        employee.updateHourlyWage(hourlyWage);
    }

    @Override
    @Transactional
    public void updateContractDailyWorkMinutes(Long id, int contractDailyWorkMinutes){
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        employee.updateContractDailyWorkMinutes(contractDailyWorkMinutes);
    }

    @Override
    @Transactional
    public ResultDTO retirementEmp(Long id, LocalDate retirementDate){
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        if(emp.getJoiningDate().isAfter(retirementDate)){
            throw new IllegalArgumentException("퇴사일은 입사일 이전일 수 없습니다");
        }

        if(emp.getRetirementDate() != null){
            throw new IllegalArgumentException("이미 퇴사 처리된 사원입니다");
        }

        emp.updateRetirementDate(retirementDate);

        return new ResultDTO("success", "사원 퇴사 처리 성공");
    }

    @Override
    @Transactional
    public ResultDTO cancelRetirement(Long id){
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        if(emp.getRetirementDate() == null){
            throw new ValidationException("이미 퇴사 취소된 사원입니다");
        }

        emp.cancelRetirement();

        return new ResultDTO("success", "퇴사 처리 취소 성공");
    }

    @Override
    @Transactional
    public ResultDTO delSelectedEmp(List<Long> ids){
        List<Employee> employees = employeeRepository.findAllById(ids);

        if(employees.size() != Set.copyOf(ids).size()
        || employees.stream().allMatch(emp -> emp.getDeleteYn().equals("Y"))){
            log.warn("조회된 사원 수와 선택된 사원 수가 맞지 않음");
            throw new IllegalArgumentException("존재하지 않는 사원이 포함되어있습니다");
        }

        employees.forEach(Employee::delete);

        return new ResultDTO("success", "사원 " + ids.size() + "명 삭제 성공");
    }

    private Specification<Employee> createSpec(EmpSearchDTO searchDTO){
        return(root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("deleteYn"), "N"));

            if(StringUtils.hasText(searchDTO.getDeptCode())){
                Long deptId = departmentRepository.findIdByCode(searchDTO.getDeptCode())
                                .orElse(null);

                predicates.add(cb.equal(root.get("deptId"), deptId));
            }

            if(StringUtils.hasText(searchDTO.getKeyword())){
                String keyword = "%" + searchDTO.getKeyword().trim() + "%";

                List<Long> ids = employeeRepository.findIdsByNameOrCode(keyword);

                predicates.add(root.get("id").in(ids));
            }

            if(StringUtils.hasText(searchDTO.getRank())){
                predicates.add(cb.equal(root.get("rank"), searchDTO.getRank()));
            }

            if("퇴직".equals(searchDTO.getEmpState())){
                predicates.add(cb.isNotNull(root.get("retirementDate")));
            } else{
                predicates.add(cb.isNull(root.get("retirementDate")));
            }

            if(searchDTO.getHourlyWage() != null){
                predicates.add(cb.equal(root.get("hourlyWage"), searchDTO.getHourlyWage()));
            }

            query.orderBy(cb.asc(root.get("id")));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Employee createEmp(EmpRequestDTO requestDTO, Map<String, Integer> lastSequences){

        Long deptId = departmentRepository.findIdByCodeAndDeleteYn(requestDTO.getDeptCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 부서입니다"));

        String empCode = generateEmpCode(requestDTO.getJoiningDate(), lastSequences);

        Employee emp = requestDTO.toEntity(deptId, empCode);

        if(employeeRepository.existsByCode(empCode)){
            throw new EntityExistsException("해당 코드의 사원이 이미 존재합니다");
        }

        return emp;
    }

    private String generateEmpCode(LocalDate joiningDate, Map<String, Integer> lastSequences) {

        String yearMonth = joiningDate.format(DateTimeFormatter.ofPattern("yyMM"));

        Integer lastSeq = lastSequences.get(yearMonth);

        if (lastSeq == null) {
            lastSeq = employeeRepository.findMaxCode(yearMonth)
                    .map(code -> Integer.parseInt(code.substring(4)))
                    .orElse(0);
        }

        int seq = lastSeq + 1;

        if (seq > 999) {
            throw new IllegalArgumentException("해당 연월의 사원코드 생성 한도를 초과했습니다");
        }

        lastSequences.put(yearMonth, seq);

        return yearMonth + String.format("%03d", seq);
    }
}
