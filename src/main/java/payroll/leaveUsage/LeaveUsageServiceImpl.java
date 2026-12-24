package payroll.leaveUsage;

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
import payroll.common.deadLine.PayrollDeadline;
import payroll.common.dto.ResultDTO;
import payroll.common.excel.ExcelRow;
import payroll.common.excel.ExcelService;
import payroll.common.excel.ExcelValidator;
import payroll.common.leave.LeavePeriod;
import payroll.entity.*;
import payroll.holiday.HolidayService;
import payroll.leaveUsage.dto.LeaveUsageRequestDTO;
import payroll.leaveUsage.dto.LeaveUsageResponseDTO;
import payroll.leaveUsage.dto.LeaveUsageSearchDTO;
import payroll.repository.AttendanceRecordRepository;
import payroll.repository.EmployeeRepository;
import payroll.repository.LeaveRecordRepository;
import payroll.repository.LeaveUsageRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LeaveUsageServiceImpl implements LeaveUsageService {
    private final LeaveUsageRepository leaveUsageRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final LeaveRecordRepository leaveRecordRepository;
    private final ExcelService excelService;
    private final ExcelValidator excelValidator;
    private final HolidayService holidayService;
    private final PayrollDeadline payrollDeadline;

    @Override
    public Page<LeaveUsageResponseDTO> findLeaveUsage(LeaveUsageSearchDTO searchDTO, Pageable pageable) {
        Specification<LeaveUsage> spec = createSpec(searchDTO);
        return leaveUsageRepository.findAll(spec, pageable)
                .map(leaveUsage -> {
                    Employee emp = employeeRepository.findById(leaveUsage.getEmpId())
                            .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));
                    String empCode = emp.getCode();
                    String empName = emp.getName();

                    return new LeaveUsageResponseDTO(leaveUsage, empCode, empName, leaveUsage.getLeaveType());
                });
    }

    @Override
    public LeaveUsageResponseDTO findLeaveUsageById(Long id) {
        LeaveUsage leaveUsage = leaveUsageRepository.findByIdAndDeleteYn(id, "N")
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 휴가 이력입니다"));

        Employee emp = employeeRepository.findById(leaveUsage.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        return new LeaveUsageResponseDTO(leaveUsage, emp.getCode(), emp.getName(), leaveUsage.getLeaveType());
    }

    @Override
    public void downloadLeaveUsageExcel(HttpServletResponse response) {
        List<String> headers = List.of("사원코드", "휴가 시작일", "휴가 종료일", "휴가 종류");

        excelService.downloadExcel("신청 휴가 등록", headers, response);
    }

    @Override
    @Transactional
    public ResultDTO saveLeaveUsage(LeaveUsageRequestDTO requestDTO) {
        Employee emp = employeeRepository.findByCodeAndDeleteYn(requestDTO.getEmpCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        Long empId = emp.getId();

        LocalDate startDate = requestDTO.getStartDate();
        LocalDate endDate = requestDTO.getEndDate();

        double usedDays = calculateUsedDays(startDate, endDate, requestDTO.getLeaveType());

        LeaveRecord leaveRecord = validateLeaveUsage(emp, requestDTO, usedDays);

        leaveRecord.useLeave(usedDays);

        LeaveUsage leaveUsage = requestDTO.toEntity(empId, usedDays);

        leaveUsageRepository.save(leaveUsage);

        // 근태 정보 저장
        startDate.datesUntil(endDate.plusDays(1))
                .filter(date ->
                        date.getDayOfWeek() != DayOfWeek.SATURDAY &&
                                date.getDayOfWeek() != DayOfWeek.SUNDAY)
                .forEach(date -> {
                    AttendanceRecord attRecord = attendanceRecordRepository
                            .findByEmpIdAndWorkDate(empId, date)
                            .orElse(null);

                    if (attRecord == null && requestDTO.getLeaveType().equals("휴가")) {
                        AttendanceRecord attendanceRecord = AttendanceRecord.builder()
                                .empId(empId)
                                .workDate(date)
                                .checkIn(null)
                                .checkOut(null)
                                .status("휴가")
                                .build();

                        attendanceRecordRepository.save(attendanceRecord);
                    }
                });

        return new ResultDTO("success", "휴가 등록 성공");
    }

    @Override
    @Transactional
    public ResultDTO uploadLeaveUsageExcel(MultipartFile file){

        List<String> headers = List.of(
                "사원코드", "휴가 시작일", "휴가 종료일", "휴가 종류");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("등록할 휴가 정보가 없습니다");
        }

        // 사원별 엑셀 내 휴가 신청 목록
        Map<Long, List<LeaveUsageRequestDTO>> employeeLeaves = new HashMap<>();

        // 휴가 현황별 누적 사용 휴가
        Map<Long, Double> accumulatedUsedDays = new HashMap<>();

        List<LeaveUsageRequestDTO> leaveUsages = excelValidator.validateRows(rows, row -> {

            List<String> v = row.getValues();

            LeaveUsageRequestDTO dto = new LeaveUsageRequestDTO();

            dto.setEmpCode(v.get(0));
            dto.setStartDate(v.get(1));
            dto.setEndDate(v.get(2));
            dto.setLeaveType(v.get(3));

            // 반차, 반반차의 종료일이 비어 있는 경우
            if (("반차".equals(dto.getLeaveType()) || "반반차".equals(dto.getLeaveType()))
                    && !StringUtils.hasText(v.get(2))) {

                dto.setEndDate(v.get(1));
            }

            excelValidator.validateDTO(dto);

            Employee emp = employeeRepository.findByCodeAndDeleteYn(dto.getEmpCode())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

            Long empId = emp.getId();

            LocalDate startDate = dto.getStartDate();
            LocalDate endDate = dto.getEndDate();

            double usedDays = calculateUsedDays(
                    startDate, endDate, dto.getLeaveType());

            LeaveRecord leaveRecord = validateLeaveUsage(emp, dto, usedDays);

            // 엑셀 내부 휴가 기간 중복 검사
            List<LeaveUsageRequestDTO> previousLeaves =
                    employeeLeaves.getOrDefault(empId, new ArrayList<>());

            for (LeaveUsageRequestDTO previous : previousLeaves) {

                if (!startDate.isAfter(previous.getEndDate()) &&
                        !endDate.isBefore(previous.getStartDate())) {

                    throw new EntityExistsException("엑셀 내 휴가 기간이 중복됩니다");
                }
            }

            // 엑셀 내부 누적 사용 휴가 검증
            Long leaveRecordId = leaveRecord.getId();

            double totalUsedDays =
                    accumulatedUsedDays.getOrDefault(leaveRecordId, 0.0) + usedDays;

            if (totalUsedDays > leaveRecord.getRemainingLeave()) {
                throw new IllegalArgumentException("누적 사용 휴가가 잔여 휴가보다 많습니다");
            }

            // 모든 검증 완료 후 검증용 데이터 저장
            previousLeaves.add(dto);
            employeeLeaves.put(empId, previousLeaves);

            accumulatedUsedDays.put(leaveRecordId, totalUsedDays);

            return dto;
        });

        leaveUsages.forEach(this::saveLeaveUsage);

        return new ResultDTO("success", "휴가 " + leaveUsages.size() + "개 등록 성공");
    }
    @Override
    @Transactional
    public ResultDTO updateLeaveUsage(Long id, LeaveUsageRequestDTO requestDTO) {
        LeaveUsage leaveUsage = leaveUsageRepository.findByIdAndDeleteYn(id, "N")
                .orElseThrow(() -> new EntityNotFoundException("휴가 정보가 존재하지 않습니다"));

        Long empId = leaveUsage.getEmpId();

        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        LocalDate previousStartDate = leaveUsage.getStartDate();
        LocalDate previousEndDate = leaveUsage.getEndDate();

        LocalDate newStartDate = requestDTO.getStartDate();
        LocalDate newEndDate = requestDTO.getEndDate();
        String newLeaveType = requestDTO.getLeaveType();

        double previousUsedDays = leaveUsage.getUsedDays();
        double newUsedDays = calculateUsedDays(newStartDate, newEndDate, newLeaveType);

        validateLeaveDeadline(previousStartDate, previousEndDate);
        validateLeaveDeadline(newStartDate, newEndDate);

        // 휴가 중복 확인
        if (leaveUsageRepository.existsLeaveUsage(empId, newStartDate, newEndDate, id) == 1) {
            throw new EntityExistsException("이미 해당 날짜에 휴가가 등록되어있습니다");
        }

        LeaveRecord previousLeaveRecord =
                findAvailableLeaveRecord(emp, previousStartDate, previousEndDate);

        LeaveRecord newLeaveRecord =
                findAvailableLeaveRecord(emp, newStartDate, newEndDate);

        // 기존 사용 휴가 복구
        previousLeaveRecord.cancelLeave(previousUsedDays);

        // 신규 사용 휴가 검증
        if (newUsedDays > newLeaveRecord.getRemainingLeave()) {

            throw new IllegalArgumentException("잔여 휴가보다 사용 휴가가 많습니다");
        }

        // 휴가 사용
        newLeaveRecord.useLeave(newUsedDays);

        // 수정 전후 휴가 날짜
        Set<LocalDate> previousDates = leaveUsage.getLeaveType().equals("휴가")
                ? getLeaveDates(previousStartDate, previousEndDate)
                : Set.of();

        Set<LocalDate> newDates = newLeaveType.equals("휴가")
                ? getLeaveDates(newStartDate, newEndDate)
                : Set.of();

        Set<LocalDate> deleteDates = new HashSet<>(previousDates);
        deleteDates.removeAll(newDates);

        Set<LocalDate> saveDates = new HashSet<>(newDates);
        saveDates.removeAll(previousDates);

        // 근태 기록 존재 확인
        for (LocalDate date : saveDates) {
            if (attendanceRecordRepository.existsByEmpIdAndWorkDate(empId, date)) {
                throw new IllegalArgumentException("해당 날짜에 근태 기록이 존재합니다");
            }
        }

        deleteLeaveAttendance(empId, deleteDates);
        saveLeaveAttendance(empId, saveDates);

        leaveUsage.update(newStartDate, newEndDate, newUsedDays, newLeaveType);

        return new ResultDTO("success", "휴가 수정 완료");
    }

    @Override
    @Transactional
    public ResultDTO deleteLeaveUsage(Long id) {
        LeaveUsage leaveUsage = leaveUsageRepository.findByIdAndDeleteYn(id, "N")
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 휴가 정보입니다"));

        Long empId = leaveUsage.getEmpId();

        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        LocalDate startDate = leaveUsage.getStartDate();
        LocalDate endDate = leaveUsage.getEndDate();

        validateLeaveDeadline(startDate, endDate);

        LeaveRecord leaveRecord = findAvailableLeaveRecord(emp, startDate, endDate);

        leaveRecord.cancelLeave(leaveUsage.getUsedDays());

        if (leaveUsage.getLeaveType().equals("휴가")) {
            deleteLeaveAttendance(empId, getLeaveDates(startDate, endDate));
        }

        leaveUsage.delete();

        return new ResultDTO("success", "휴가 정보 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteSelectedLeaveUsage(List<Long> ids) {
        List<LeaveUsage> leaveUsages = leaveUsageRepository.findAllById(ids);

        if (leaveUsages.size() != Set.copyOf(ids).size()) {
            throw new IllegalArgumentException("존재하지 않는 휴가 이력이 포함되어있습니다");
        }

        leaveUsages.forEach(leaveUsage ->
                deleteLeaveUsage(leaveUsage.getId()));

        return new ResultDTO("success", "신청 휴가 " + ids.size() + "개 삭제 성공");
    }


    private Specification<LeaveUsage> createSpec(LeaveUsageSearchDTO searchDTO) {
        return ((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Employee> emp = query.from(Employee.class);

            subquery.select(emp.get("id"))
                    .where(cb.equal(emp.get("deleteYn"), "N"));

            predicates.add(root.get("empId").in(subquery));

            predicates.add(cb.equal(root.get("deleteYn"), "N"));

            if (StringUtils.hasText(searchDTO.getKeyword())) {
                String keyword = "%" + searchDTO.getKeyword().trim() + "%";

                List<Long> empIds = employeeRepository.findIdsByNameOrCode(keyword);

                predicates.add(root.get("empId").in(empIds));
            }

            if (searchDTO.getStartDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("startDate"), searchDTO.getStartDate()));
            }

            if (searchDTO.getEndDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("endDate"), searchDTO.getEndDate()));
            }

            query.orderBy(
                    cb.desc(root.get("startDate")),
                    cb.desc(root.get("id"))
            );

            return cb.and(predicates.toArray(new Predicate[0]));
        });
    }

    // 주말을 제외한 휴가 날짜 반환
    private Set<LocalDate> getLeaveDates(LocalDate startDate, LocalDate endDate) {

        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("휴가 날짜를 다시 입력해주세요");
        }

        // 현재 연도별 휴가 관리 구조에서는 연도에 걸친 신청을 제한
        if (startDate.getYear() != endDate.getYear()) {
            throw new IllegalArgumentException("연도가 다른 휴가는 나누어 신청해주세요");
        }

        // 주말, 공휴일 제외 휴가 날짜 Set으로 반환
        Set<LocalDate> dates = startDate.datesUntil(endDate.plusDays(1))
                .filter(date -> date.getDayOfWeek() != DayOfWeek.SATURDAY
                        && date.getDayOfWeek() != DayOfWeek.SUNDAY
                        && !holidayService.isHoliday(date))
                .collect(Collectors.toSet());

        if (dates.isEmpty()) {
            throw new IllegalArgumentException("휴가 사용일이 존재하지 않습니다");
        }

        return dates;
    }

    private LeaveRecord validateLeaveUsage(Employee emp, LeaveUsageRequestDTO requestDTO, double usedDays) {
        Long empId = emp.getId();

        LocalDate startDate = requestDTO.getStartDate();
        LocalDate endDate = requestDTO.getEndDate();

        validateLeaveDeadline(startDate, endDate);

        LeaveRecord leaveRecord = findAvailableLeaveRecord(emp, startDate, endDate);

        if (leaveRecord.getRemainingLeave() < usedDays) {
            throw new IllegalArgumentException("잔여 휴가보다 사용 휴가가 많습니다");
        }

        // 근태 기록 존재 확인
        if (attendanceRecordRepository.existsWorkedAttendance(empId, startDate, endDate) == 1) {
            throw new EntityExistsException("해당 날에 근무 기록이 존재합니다");
        }

        // 기존 휴가 중복 신청 방지
        if (leaveUsageRepository.existsLeaveUsage(empId, startDate, endDate, null) == 1) {
            throw new EntityExistsException("해당 날에 이미 휴가가 존재합니다");
        }

        return leaveRecord;
    }

    private void saveLeaveAttendance(Long empId, Set<LocalDate> dates) {
        dates.forEach(date -> {
            AttendanceRecord attendanceRecord = AttendanceRecord.builder()
                    .empId(empId)
                    .workDate(date)
                    .checkIn(null)
                    .checkOut(null)
                    .status("휴가")
                    .build();

            AttendanceRecord existsAttendance = attendanceRecordRepository.findByEmpIdAndWorkDate(empId, date)
                    .orElse(null);
            if (existsAttendance == null || List.of("휴가", "반차", "반반차").contains(existsAttendance.getStatus())) {
                attendanceRecordRepository.save(attendanceRecord);
            } else {
                throw new EntityExistsException("근로 기록이 존재하는 날이 포함되어 있습니다");
            }
        });
    }

    private void deleteLeaveAttendance(Long empId, Set<LocalDate> dates) {
        dates.forEach(date -> {
            attendanceRecordRepository.findByEmpIdAndWorkDate(empId, date)
                    .filter(record ->
                            record.getStatus().equals("휴가"))
                    .ifPresent(attendanceRecordRepository::delete);
        });
    }

    private double calculateUsedDays(LocalDate startDate, LocalDate endDate, String leaveType) {
        Set<LocalDate> dates = getLeaveDates(startDate, endDate);

        if (!leaveType.equals("휴가") && !startDate.equals(endDate)) {
            throw new IllegalArgumentException("반차와 반반차는 하루만 신청할 수 있습니다");
        }

        return switch (leaveType) {
            case "휴가" -> dates.size();
            case "반차" -> 0.5;
            case "반반차" -> 0.25;
            default -> throw new IllegalArgumentException("잘못된 휴가 종류입니다");
        };
    }

    // 사용 가능한 휴가 현황 조회
    private LeaveRecord findAvailableLeaveRecord(Employee emp,
                                                 LocalDate startDate,
                                                 LocalDate endDate) {

        // 휴가 기간 중 초기화되는 월이 포함되는지 확인
        YearMonth month = YearMonth.from(startDate).plusMonths(1);

        while (!month.isAfter(YearMonth.from(endDate))) {
            if (LeavePeriod.isLeaveReset(emp, month.atDay(1))) {
                throw new IllegalArgumentException("휴가 초기화 시점이 포함된 휴가는 나누어 신청해주세요");
            }

            month = month.plusMonths(1);
        }

        // 당월 휴가 현황 조회
        LeaveRecord leaveRecord = leaveRecordRepository
                .findByEmpIdAndYearAndMonth(emp.getId(), startDate.getYear(), startDate.getMonthValue())
                .orElse(null);

        if (leaveRecord != null) {
            return leaveRecord;
        }

        // 휴가 초기화 여부 확인
        if (LeavePeriod.isLeaveReset(emp, startDate)) {
            throw new IllegalArgumentException("당월 휴가 현황을 먼저 등록해주세요");
        }

        // 휴가 초기화 기준월
        YearMonth resetMonth = LeavePeriod.getLeaveResetMonth(emp, startDate);

        // 초기화 기간 내 최근 휴가 현황 조회
        return leaveRecordRepository.findRecentLeaveRecord(
                        emp.getId(),
                        resetMonth.getYear(), resetMonth.getMonthValue(),
                        startDate.getYear(), startDate.getMonthValue())
                .orElseThrow(() -> new EntityNotFoundException("휴가 현황을 먼저 등록해주세요"));
    }

    private void validateLeaveDeadline(LocalDate startDate, LocalDate endDate){
        YearMonth month = YearMonth.from(startDate);
        YearMonth endMonth = YearMonth.from(endDate);

        while(!month.isAfter(endMonth)){
            payrollDeadline.validateEditable(month);

            month = month.plusMonths(1);
        }
    }
}
