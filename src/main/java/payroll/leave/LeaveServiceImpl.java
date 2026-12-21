package payroll.leave;

import jakarta.persistence.EntityExistsException;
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
import payroll.common.dto.ResultDTO;
import payroll.common.excel.ExcelRow;
import payroll.common.excel.ExcelService;
import payroll.common.excel.ExcelValidator;
import payroll.common.leave.LeavePeriod;
import payroll.common.security.CustomUserDetails;
import payroll.entity.Employee;
import payroll.entity.LeaveHistory;
import payroll.entity.LeaveRecord;
import payroll.leave.dto.*;
import payroll.repository.EmployeeRepository;
import payroll.repository.LeaveHistoryRepository;
import payroll.repository.LeaveRecordRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LeaveServiceImpl implements LeaveService {

    private final LeaveRecordRepository leaveRecordRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveHistoryRepository leaveHistoryRepository;
    private final ExcelService excelService;
    private final ExcelValidator excelValidator;

    @Override
    public Page<LeaveResponseDTO> findLeaveAll(LeaveSearchDTO searchDTO,
                                               Pageable pageable) {
        Specification<LeaveRecord> spec = createSpec(searchDTO);

        return leaveRecordRepository.findAll(spec, pageable)
                .map(leaveRecord -> {
                    Employee emp = employeeRepository.findById(leaveRecord.getEmpId())
                            .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));
                    String empCode = emp.getCode();
                    String empName = emp.getName();

                    return new LeaveResponseDTO(leaveRecord, empCode, empName);
                });
    }

    @Override
    public LeaveResponseDTO findLeaveById(Long id) {
        LeaveRecord leaveRecord = leaveRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 휴가 정보입니다"));

        Employee emp = employeeRepository.findById(leaveRecord.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        return new LeaveResponseDTO(leaveRecord, emp.getCode(), emp.getName());
    }

    @Override
    @Transactional
    public void downloadLeaveRecordExcel(String type, String yearMonth, HttpServletResponse response) {
        List<String> headers = List.of("사원코드", "사원명", "연도", "월", "발생 휴가 일 수", "휴가 발생 사유");
        if(type.equals("ANNUAL")) {
            YearMonth targetMonth = YearMonth.parse(yearMonth);

            validateExcelPeriod(type, targetMonth);

            int year = targetMonth.getYear();
            int month = targetMonth.getMonthValue();

            LocalDate baseDate = targetMonth.atDay(1);
            LocalDate oneYearAgo = baseDate.minusYears(1);

            List<Employee> employees;
            List<List<String>> rows = new ArrayList<>();

            employees = employeeRepository.findAnnualLeaveEmployees(year, oneYearAgo, baseDate);

            if (employees.isEmpty()) {
                throw new IllegalArgumentException("등록할 휴가 대상 사원이 없습니다");
            }

            for (Employee emp : employees) {
                rows.add(List.of(
                        emp.getCode(),
                        emp.getName(),
                        String.valueOf(year),
                        String.valueOf(month),
                        "",
                        "정기 연차 발생"
                ));
            }

            excelService.downloadExcel("휴가 등록", headers, rows, response);

            return;
        }

        excelService.downloadExcel("휴가 등록", headers, response);
    }

    @Override
    @Transactional
    public ResultDTO saveLeave(LeaveRequestDTO requestDTO, CustomUserDetails userDetails) {

        Employee emp = employeeRepository.findByCode(requestDTO.getEmpCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        if(!leaveRecordRepository.existsByEmpIdAndYearAndMonthAndDeleteYn(emp.getId(), requestDTO.getYear(), requestDTO.getMonth(), "N")) {

            LeaveRecord leaveRecord = createLeaveRecord(requestDTO, emp);

            leaveRecordRepository.save(leaveRecord);
            leaveHistoryRepository.save(leaveHistoryBuilder(emp, requestDTO, userDetails));
        } else{
            LeaveRecord leaveRecord = leaveRecordRepository.findByEmpIdAndYearAndMonth(emp.getId(), requestDTO.getYear(), requestDTO.getMonth())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 휴가 정보입니다"));

            leaveRecord.addLeave(requestDTO);
            leaveHistoryRepository.save(leaveHistoryBuilder(emp, requestDTO, userDetails));
        }

        return new ResultDTO("success", "휴가 정보 저장 성공");
    }


    @Override
    @Transactional
    public ResultDTO uploadLeaveRecordExcel(MultipartFile file, String type) {
        List<String> headers = List.of("사원코드", "사원명", "연도", "월", "발생 휴가 수");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("등록할 휴가 정보가 없습니다");
        }

        Set<Long> empIds = new HashSet<>();
        Set<String> targetYearMonths = new HashSet<>();

        List<LeaveRecord> leaveRecords = excelValidator.validateRows(rows, row -> {

            List<String> v = row.getValues();

            LeaveRequestDTO dto = new LeaveRequestDTO();

            dto.setEmpCode(v.get(0));

            dto.setYearMonth(
                    String.format("%04d-%02d",
                            Integer.parseInt(v.get(2)),
                            Integer.parseInt(v.get(3)))
            );

            double accruedLeave = Double.parseDouble(v.get(4));

            if (!Double.isFinite(accruedLeave)) {
                throw new IllegalArgumentException("올바른 발생 휴가 수를 입력해주세요");
            }

            dto.setAccruedLeave(accruedLeave);

            // DTO 유효성 검증
            excelValidator.validateDTO(dto);

            YearMonth targetMonth = YearMonth.parse(dto.getYearMonth());

            // 등록 유형 및 연월 검증
            validateExcelPeriod(type, targetMonth);

            // 동일 연월 검증
            if (!targetYearMonths.isEmpty() &&
                    !targetYearMonths.contains(dto.getYearMonth())) {
                throw new IllegalArgumentException("휴가 부여 연월이 일치하지 않습니다");
            }

            targetYearMonths.add(dto.getYearMonth());

            // 사원 조회
            Employee emp = employeeRepository.findByCode(dto.getEmpCode())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

            // 등록 유형별 대상 사원 검증
            if ("ANNUAL".equals(type)){
                validateAnnualLeaveEmployee(emp, dto.getYear());
            } else{
                if (!isMonthlyLeaveEmployee(emp, targetMonth)){
                    throw new IllegalArgumentException("해당 연월의 월차 부여 대상 사원이 아닙니다");
                }
            }

            // 엑셀 내부 중복 검증
            if (!empIds.add(emp.getId())) {
                throw new IllegalArgumentException("엑셀 내 중복된 사원입니다");
            }

            // 휴가 현황 검증 및 생성
            return createLeaveRecord(dto, emp);
        });

        leaveRecordRepository.saveAll(leaveRecords);

        return new ResultDTO(
                "success",
                "휴가 " + leaveRecords.size() + "건 등록 성공"
        );
    }

    @Override
    @Transactional
    public ResultDTO updateLeave(Long id, LeaveUpdateRequestDTO requestDTO) {
        LeaveRecord leaveRecord = leaveRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("사원에 대한 휴가 정보가 존재하지 않습니다"));

        leaveRecord.update(requestDTO);

        return new ResultDTO("success", "휴가 정보 수정 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteLeave(Long id) {
        LeaveRecord leaveRecord = leaveRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 휴가 정보입니다"));

        leaveRecord.delete();

        return new ResultDTO("success", "휴가 정보 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteSelectedLeave(List<Long> ids) {
        List<LeaveRecord> leaveRecords = leaveRecordRepository.findAllById(ids);

        if (leaveRecords.size() != Set.copyOf(ids).size() &&
                leaveRecords.stream().allMatch(record -> record.getDeleteYn().equals("Y"))) {
            throw new IllegalArgumentException("존재하지 않는 휴가 정보가 포함되어 있습니다");
        }
        leaveRecords.forEach(LeaveRecord::delete);

        return new ResultDTO("success", "휴가 정보 " + ids.size() + "건 삭제 성공");
    }


    public Specification<LeaveRecord> createSpec(LeaveSearchDTO searchDTO) {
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
                predicates.add(cb.equal(root.get("year"), searchDTO.getYear()));
            }
            if (searchDTO.getMonth() != null) {
                predicates.add(cb.equal(root.get("month"), searchDTO.getMonth()));
            }

            query.orderBy(
                    cb.desc(root.get("year")),
                    cb.desc(root.get("month")),
                    cb.asc(root.get("empId"))
            );

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private LeaveRecord createLeaveRecord(LeaveRequestDTO requestDTO, Employee emp) {

        Long empId = emp.getId();

        LocalDate requestDate = LocalDate.of(
                requestDTO.getYear(), requestDTO.getMonth(), 1
        );

        LocalDate previousDate = requestDate.minusMonths(1);

        double carriedLeave = 0;

        if (!LeavePeriod.isLeaveReset(emp, requestDate)) {

            YearMonth resetMonth = LeavePeriod.getLeaveResetMonth(emp, requestDate);

            carriedLeave = leaveRecordRepository.findRecentLeaveRecord(
                            empId,
                            resetMonth.getYear(), resetMonth.getMonthValue(),
                            previousDate.getYear(), previousDate.getMonthValue())
                    .map(LeaveRecord::getRemainingLeave)
                    .orElse(0.0);
        }

        return requestDTO.toEntity(empId, carriedLeave);
    }

    private LeaveHistory leaveHistoryBuilder(Employee emp, LeaveRequestDTO requestDTO, CustomUserDetails userDetails){
        return LeaveHistory.builder()
                .empId(emp.getId())
                .year(requestDTO.getYear())
                .month(requestDTO.getMonth())
                .accruedLeave(requestDTO.getAccruedLeave())
                .accruedReason(requestDTO.getAccruedReason())
                .userId(userDetails.getUsername())
                .build();
    }

    // 엑셀 등록 유형 및 연월 검증
    private void validateExcelPeriod(String type, YearMonth targetMonth) {
        if ("ANNUAL".equals(type) && targetMonth.getMonthValue() != 1) {
            throw new IllegalArgumentException("정기 연차는 1월에만 등록할 수 있습니다");
        }
    }

    // 정기연차 부여 대상 검증
    private void validateAnnualLeaveEmployee (Employee emp, int year){

        LocalDate baseDate = LocalDate.of(year, 1, 1);
        LocalDate oneYearAgo = baseDate.minusYears(1);

        if (!"N".equals(emp.getDeleteYn())) {
            throw new EntityNotFoundException("존재하지 않는 사원입니다");
        }

        if (emp.getJoiningDate().isAfter(oneYearAgo)) {
            throw new IllegalArgumentException("해당 연도 1월 1일 기준 입사 1년 미만인 사원입니다");
        }

        if (emp.getRetirementDate() != null &&
                emp.getRetirementDate().isBefore(baseDate)) {
            throw new IllegalArgumentException("해당 연도 1월 1일 기준 퇴사한 사원입니다");
        }
    }

    // 월차 부여 대상 확인
    private boolean isMonthlyLeaveEmployee(Employee emp, YearMonth targetMonth) {

        if (!"N".equals(emp.getDeleteYn())) {
            return false;
        }

        for (int i = 1; i <= 11; i++) {
            LocalDate accruedDate = emp.getJoiningDate().plusMonths(i);

            if (!YearMonth.from(accruedDate).equals(targetMonth)) {
                continue;
            }

            if (emp.getRetirementDate() != null &&
                    emp.getRetirementDate().isBefore(accruedDate)) {
                return false;
            }

            return true;
        }

        return false;
    }
}
