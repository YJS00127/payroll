package payroll.leave;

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
import payroll.common.deadline.PayrollDeadline;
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
    private final PayrollDeadline payrollDeadline;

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

        saveLeaveRecord(emp, requestDTO, userDetails);

        return new ResultDTO("success", "휴가 정보 저장 성공");
    }

    @Override
    @Transactional
    public ResultDTO uploadLeaveRecordExcel(MultipartFile file, String type, CustomUserDetails userDetails) {
        List<String> headers = List.of("사원코드", "사원명", "연도", "월", "발생 휴가 일 수", "휴가 발생 사유");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("등록할 휴가 정보가 없습니다");
        }

        Set<Long> empIds = new HashSet<>();
        Set<String> targetYearMonths = new HashSet<>();

        List<LeaveRequestDTO> leaveRequestDTOS = excelValidator.validateRows(rows, row -> {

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
                throw new IllegalArgumentException("올바른 발생 휴가 일 수를 입력해주세요");
            }

            dto.setAccruedLeave(accruedLeave);
            dto.setReason(v.get(5));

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
                validateOtherLeaveEmployee(emp, targetMonth);
            }

            // 엑셀 내부 중복 검증
            if (type.equals("ANNUAL") && !empIds.add(emp.getId())) {
                throw new IllegalArgumentException("엑셀 내 중복된 사원이 존재합니다");
            }

            // 휴가 현황 검증 및 생성
            saveLeaveRecord(emp, dto, userDetails);

            return dto;
        });

        return new ResultDTO("success", "휴가 " + leaveRequestDTOS.size() + "건 등록 성공");
    }

    @Override
    @Transactional
    public ResultDTO updateLeave(Long id, LeaveUpdateRequestDTO requestDTO, CustomUserDetails userDetails) {
        LeaveRecord leaveRecord = leaveRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("사원에 대한 휴가 정보가 존재하지 않습니다"));

        payrollDeadline.validateEditable(YearMonth.of(leaveRecord.getYear(), leaveRecord.getMonth()));

        double previousTotalLeave = leaveRecord.getTotalLeave();
        double previousAccruedLeave = leaveRecord.getAccruedLeave();
        double previousUsedLeave = leaveRecord.getUsedLeave();

        Employee emp = employeeRepository.findByCode(requestDTO.getEmpCode())
                        .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        leaveRecord.update(requestDTO);

        leaveHistoryRepository.save(
                LeaveHistory.builder()
                        .empId(emp.getId())
                        .year(leaveRecord.getYear())
                        .month(leaveRecord.getMonth())
                        .actionType(LeaveActionType.UPDATE)
                        .previousTotalLeave(previousTotalLeave)
                        .currentTotalLeave(leaveRecord.getTotalLeave())
                        .previousAccruedLeave(previousAccruedLeave)
                        .currentAccruedLeave(leaveRecord.getAccruedLeave())
                        .previousUsedLeave(previousUsedLeave)
                        .currentUsedLeave(leaveRecord.getUsedLeave())
                        .reason(requestDTO.getReason())
                        .userId(userDetails.getUsername())
                        .build()
        );

        return new ResultDTO("success", "휴가 정보 수정 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteLeave(Long id, String reason, CustomUserDetails userDetails) {
        LeaveRecord leaveRecord = leaveRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 휴가 정보입니다"));

        deleteLeaveRecord(leaveRecord, reason, userDetails);

        return new ResultDTO("success", "휴가 정보 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteSelectedLeave(LeaveDeleteRequestDTO requestDTO, CustomUserDetails userDetails) {

        List<LeaveRecord> leaveRecords = leaveRecordRepository.findAllById(requestDTO.getIds());

        if (leaveRecords.size() != Set.copyOf(requestDTO.getIds()).size() ||
                leaveRecords.stream().anyMatch(record -> record.getDeleteYn().equals("Y"))) {
            throw new IllegalArgumentException("존재하지 않는 휴가 정보가 포함되어 있습니다");
        }

        for(LeaveRecord record : leaveRecords){
            deleteLeaveRecord(record, requestDTO.getReason(), userDetails);
        }

        return new ResultDTO("success", "휴가 정보 " + leaveRecords.size() + "건 삭제 성공");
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

    private void saveLeaveRecord(Employee emp, LeaveRequestDTO requestDTO, CustomUserDetails userDetails){
        payrollDeadline.validateEditable(YearMonth.of(requestDTO.getYear(), requestDTO.getMonth()));

        LeaveRecord leaveRecord = leaveRecordRepository.findByEmpIdAndYearAndMonth(emp.getId(), requestDTO.getYear(), requestDTO.getMonth())
                .orElse(null);

        double previousTotalLeave = 0;
        double previousAccruedLeave = 0;
        double previousUsedLeave = 0;

        if(leaveRecord == null){
            leaveRecord = createLeaveRecord(requestDTO, emp);
            leaveRecordRepository.save(leaveRecord);
        } else {
            previousTotalLeave = leaveRecord.getTotalLeave();
            previousAccruedLeave = leaveRecord.getAccruedLeave();
            previousUsedLeave = leaveRecord.getUsedLeave();
            leaveRecord.addLeave(requestDTO);
        }

        leaveHistoryRepository.save(
                LeaveHistory.builder()
                        .empId(emp.getId())
                        .year(leaveRecord.getYear())
                        .month(leaveRecord.getMonth())
                        .actionType(LeaveActionType.CREATE)
                        .previousTotalLeave(previousTotalLeave)
                        .currentTotalLeave(leaveRecord.getTotalLeave())
                        .previousAccruedLeave(previousAccruedLeave)
                        .currentAccruedLeave(leaveRecord.getAccruedLeave())
                        .previousUsedLeave(previousUsedLeave)
                        .currentUsedLeave(leaveRecord.getUsedLeave())
                        .reason(requestDTO.getReason())
                        .userId(userDetails.getUsername())
                        .build()
        );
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

    private void deleteLeaveRecord(LeaveRecord leaveRecord, String reason, CustomUserDetails userDetails){
        if(leaveRecord.getDeleteYn().equals("Y")){
            throw new IllegalArgumentException("이미 삭제된 휴가 정보입니다");
        }

        payrollDeadline.validateEditable(YearMonth.of(leaveRecord.getYear(), leaveRecord.getMonth()));

        leaveHistoryRepository.save(
                LeaveHistory.builder()
                        .empId(leaveRecord.getEmpId())
                        .year(leaveRecord.getYear())
                        .month(leaveRecord.getMonth())
                        .actionType(LeaveActionType.DELETE)
                        .previousTotalLeave(leaveRecord.getTotalLeave())
                        .currentTotalLeave(leaveRecord.getTotalLeave() - leaveRecord.getAccruedLeave())
                        .previousAccruedLeave(leaveRecord.getAccruedLeave())
                        .currentAccruedLeave(0)
                        .previousUsedLeave(leaveRecord.getUsedLeave())
                        .currentUsedLeave(0)
                        .reason(reason)
                        .userId(userDetails.getUsername())
                        .build()
        );

        leaveRecord.delete();
    }

    // 엑셀 등록 유형 및 연월 검증
    private void validateExcelPeriod(String type, YearMonth targetMonth) {
        if ("ANNUAL".equals(type) && targetMonth.getMonthValue() != 1) {
            throw new IllegalArgumentException("정기 연차는 1월에만 등록할 수 있습니다");
        }
    }

    // 정기연차 부여 대상 검증
    private void validateAnnualLeaveEmployee(Employee emp, int year){

        LocalDate baseDate = LocalDate.of(year, 1, 1);
        LocalDate oneYearAgo = baseDate.minusYears(1);

        if(!"N".equals(emp.getDeleteYn())) {
            throw new EntityNotFoundException("존재하지 않는 사원입니다");
        }

        if(emp.getJoiningDate().isAfter(oneYearAgo)) {
            throw new IllegalArgumentException("해당 연도 1월 1일 기준 입사 1년 미만인 사원입니다");
        }

        if(emp.getRetirementDate() != null &&
                emp.getRetirementDate().isBefore(baseDate)) {
            throw new IllegalArgumentException("해당 연도 1월 1일 기준 퇴사한 사원입니다");
        }

        if(leaveHistoryRepository.existsByEmpIdAndYearAndMonthAndReason(emp.getId(), year, 1, "정기 연차 발생")){
            throw new IllegalArgumentException("이미 정기 연차가 발생한 사원입니다");
        }
    }

    private void validateOtherLeaveEmployee(Employee emp, YearMonth targetMonth){

        if (!"N".equals(emp.getDeleteYn())) {
            throw new EntityNotFoundException("존재하지 않는 사원입니다");
        }

        LocalDate startDate = targetMonth.atDay(1);
        LocalDate endDate = targetMonth.atEndOfMonth();

        if(emp.getJoiningDate().isAfter(endDate) ||
                (emp.getRetirementDate() != null &&
                        emp.getRetirementDate().isBefore(startDate))){

            throw new IllegalArgumentException("해당 연월에 재직한 사원이 아닙니다");
        }
    }
}
