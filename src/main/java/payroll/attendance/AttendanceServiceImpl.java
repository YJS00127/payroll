package payroll.attendance;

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
import payroll.attendance.dto.AttendanceRequestDTO;
import payroll.attendance.dto.AttendanceResponseDTO;
import payroll.attendance.dto.AttendanceSearchDTO;
import payroll.common.deadLine.PayrollDeadline;
import payroll.common.dto.ResultDTO;
import payroll.common.excel.ExcelRow;
import payroll.common.excel.ExcelService;
import payroll.common.excel.ExcelValidator;
import payroll.entity.AttendanceRecord;
import payroll.entity.Employee;
import payroll.holiday.HolidayService;
import payroll.repository.AttendanceRecordRepository;
import payroll.repository.EmployeeRepository;
import payroll.workHistory.WorkService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRecordRepository attendanceRecordRepository;
    private final EmployeeRepository employeeRepository;
    private final WorkService workService;
    private final HolidayService holidayService;
    private final ExcelService excelService;
    private final ExcelValidator excelValidator;
    private final PayrollDeadline payrollDeadline;


    @Override
    public Page<AttendanceResponseDTO> getAttendance(AttendanceSearchDTO searchDTO,
                                                     Pageable pageable) {
        Specification<AttendanceRecord> spec = createSpec(searchDTO);

        return attendanceRecordRepository.findAll(spec, pageable)
                .map(attendanceRecord -> {
                    Employee emp = employeeRepository.findById(attendanceRecord.getEmpId())
                            .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

                    return new AttendanceResponseDTO(attendanceRecord, emp);
                });
    }

    @Override
    public AttendanceResponseDTO getAttendanceById(Long id) {
        AttendanceRecord attendanceRecord = attendanceRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 근태 기록입니다"));

        Employee emp = employeeRepository.findById(attendanceRecord.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        return new AttendanceResponseDTO(attendanceRecord, emp);
    }

    @Override
    public void downloadAttendanceExcel(HttpServletResponse response) {
        List<String> headers = List.of(
                "사원코드", "근로일", "출근 시간", "퇴근 시간", "근로 상태");

        excelService.downloadExcel("근태등록", headers, response);
    }

    @Override
    @Transactional
    public ResultDTO saveAttendance(AttendanceRequestDTO requestDTO) {
        AttendanceRecord attendance = createAttendance(requestDTO);

        attendanceRecordRepository.save(attendance);

        workService.autoSaveWork(attendance);

        return new ResultDTO("success", "근로 정보 저장 성공");
    }

    @Override
    @Transactional
    public ResultDTO uploadAttendanceExcel(MultipartFile file) {
        List<String> headers = List.of(
                "사원코드", "근로일", "출근 시간", "퇴근 시간", "근로 상태");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("등록될 근태 정보가 없습니다");
        }

        Set<String> attendanceKeys = new HashSet<>();

        List<AttendanceRecord> attendances = excelValidator.validateRows(rows, row -> {
            List<String> v = row.getValues();

            AttendanceRequestDTO dto = new AttendanceRequestDTO();

            dto.setEmpCode(v.get(0));
            dto.setWorkDate((v.get(1)));
            dto.setCheckIn(parseExcelTime(v.get(2), "출근 시간"));
            dto.setCheckOut(parseExcelTime(v.get(3), "퇴근 시간"));
            dto.setStatus(v.get(4));

            excelValidator.validateDTO(dto);

            AttendanceRecord attendance = createAttendance(dto);

            String key = attendance.getEmpId() + "-" + attendance.getWorkDate();

            if(!attendanceKeys.add(key)) {
                throw new EntityExistsException("엑셀 내 중복된 근로 기록입니다");
            }

            return attendance;
        });

        attendanceRecordRepository.saveAll(attendances);
        attendanceRecordRepository.flush();

        Set<String> updateTargets = new HashSet<>();

        for (AttendanceRecord attendance : attendances) {

            Long empId = attendance.getEmpId();
            int year = attendance.getWorkDate().getYear();
            int month = attendance.getWorkDate().getMonthValue();

            String target = empId + "-" + year + "-" + month;

            if (updateTargets.add(target)) {
                workService.autoSaveWork(attendance);
            }
        }

        return new ResultDTO("success", "근태 " + attendances.size() + "건 등록 성공");
    }
    
    @Override
    @Transactional
    public ResultDTO updateAttendance(Long id, AttendanceRequestDTO requestDTO) {
        Employee emp = employeeRepository.findByCode(requestDTO.getEmpCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        AttendanceRecord attendance = attendanceRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("해당 근로 정보가 존재하지 않습니다"));

        long empId = attendance.getEmpId();
        int year = attendance.getWorkDate().getYear();
        int month = attendance.getWorkDate().getMonthValue();

        // 마감일 검증
        payrollDeadline.validateEditable(YearMonth.of(year, month));

        YearMonth newMonth = YearMonth.from(requestDTO.getWorkDate());

        if(!YearMonth.of(year, month).equals(newMonth)){
            payrollDeadline.validateEditable(newMonth);
        }
        //

        Map<String, Integer> work = calculateWorkHour(requestDTO, emp);

        attendance.update(requestDTO, empId,
                work.get("workMinutes"),
                work.get("overtimeWorkMinutes"),
                work.get("holidayWorkMinutes"),
                work.get("deductionMinutes")
        );

        workService.autoUpdateWorkHistory(empId, year, month);

        return new ResultDTO("success", "근로 정보 수정 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteAttendance(Long id) {
        AttendanceRecord attendance = attendanceRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("근로 정보가 존재하지 않습니다"));

        payrollDeadline.validateEditable(YearMonth.from(attendance.getWorkDate()));

        attendanceRecordRepository.delete(attendance);
        attendanceRecordRepository.flush();

        long empId = attendance.getEmpId();
        int year = attendance.getWorkDate().getYear();
        int month = attendance.getWorkDate().getMonthValue();

        workService.autoUpdateWorkHistory(empId, year, month);

        return new ResultDTO("success", "근로 정보 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteSelectedAttendance(List<Long> ids) {
        List<AttendanceRecord> attendances = attendanceRecordRepository.findAllById(ids);

        if (attendances.size() != Set.copyOf(ids).size()) {
            throw new EntityNotFoundException("존재하지 않은 근로 정보입니다");
        }

        Set<YearMonth> targetMonths = new HashSet<>();

        for (AttendanceRecord attendance : attendances) {

            YearMonth targetMonth = YearMonth.from(attendance.getWorkDate());

            if (targetMonths.add(targetMonth)) {
                payrollDeadline.validateEditable(targetMonth);
            }
        }

        attendanceRecordRepository.deleteAll(attendances);
        attendanceRecordRepository.flush();

        Set<String> updateTargets = new HashSet<>();

        for (AttendanceRecord attendance : attendances) {
            long empId = attendance.getEmpId();
            int year = attendance.getWorkDate().getYear();
            int month = attendance.getWorkDate().getMonthValue();

            String target = empId + "-" + year + "-" + month;

            if (updateTargets.add(target)) {
                workService.autoUpdateWorkHistory(empId, year, month);
            }
        }

        return new ResultDTO("success", "근태 " + ids.size() + "건 삭제 성공");
    }


    private Specification<AttendanceRecord> createSpec(AttendanceSearchDTO searchDTO) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Employee> emp = subquery.from(Employee.class);

            subquery.select(emp.get("id"))
                    .where(cb.equal(emp.get("deleteYn"), "N"));

            predicates.add(root.get("empId").in(subquery));

            if (StringUtils.hasText(searchDTO.getKeyword())) {
                String keyword = "%" + searchDTO.getKeyword().trim() + "%";

                List<Long> empIds = employeeRepository.findIdsByNameOrCode(keyword);

                predicates.add(root.get("empId").in(empIds));
            }

            if (searchDTO.getYear() != null) {
                predicates.add(cb.equal(cb.function("YEAR", Integer.class, root.get("workDate")), searchDTO.getYear()));
            }
            if (searchDTO.getMonth() != null) {
                predicates.add(cb.equal(cb.function("MONTH", Integer.class, root.get("workDate")), searchDTO.getMonth()));
            }

            query.orderBy(
                    cb.desc(root.get("workDate")),
                    cb.asc(root.get("empId"))
            );

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private AttendanceRecord createAttendance(AttendanceRequestDTO requestDTO) {

        Employee emp = employeeRepository.findByCodeAndDeleteYn(requestDTO.getEmpCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        LocalDate workDate = requestDTO.getWorkDate();

        payrollDeadline.validateEditable(YearMonth.from(workDate));

        if (attendanceRecordRepository.existsByEmpIdAndWorkDate(emp.getId(), workDate)) {
            throw new EntityExistsException("이미 존재하는 근로 기록입니다");
        }

        Map<String, Integer> work = calculateWorkHour(requestDTO, emp);

        String status = requestDTO.getStatus();

        if (holidayService.isHoliday(workDate) && work.get("holidayWorkMinutes") > 0) {
            status = "휴일 근로";
        }

        return AttendanceRecord.builder()
                .empId(emp.getId())
                .workDate(workDate)
                .checkIn(requestDTO.getCheckIn())
                .checkOut(requestDTO.getCheckOut())
                .workMinutes(work.get("workMinutes"))
                .overtimeWorkMinutes(work.get("overtimeWorkMinutes"))
                .holidayWorkMinutes(work.get("holidayWorkMinutes"))
                .deductionMinutes(work.get("deductionMinutes"))
                .status(status)
                .build();
    }

    private LocalTime parseExcelTime(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalTime.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + " 형식을 확인해주세요");
        }
    }

    private Map<String, Integer> calculateWorkHour(AttendanceRequestDTO requestDTO, Employee emp) {
        int workMinutes = 0;
        int overtimeWorkMinutes = 0;
        int holidayWorkMinutes = 0;
        int deductionMinutes = 0;

        int totalWorkMinutes = 0;

        if (requestDTO.getStatus().equals("결근") || requestDTO.getStatus().equals("휴가") || requestDTO.getStatus().equals("병가")) {
            deductionMinutes = emp.getContractDailyWorkMinutes();
        } else {
            totalWorkMinutes = (int) ChronoUnit.MINUTES.between(requestDTO.getCheckIn(), requestDTO.getCheckOut());

            if (totalWorkMinutes <= 0) {
                throw new IllegalArgumentException("출퇴근 시간을 확인해주세요");
            }
        }

        LocalDate workDate = requestDTO.getWorkDate();

        int breakMinutes = 0;

        if (totalWorkMinutes >= 480) {
            breakMinutes = 60;
        } else if (totalWorkMinutes >= 240) {
            breakMinutes = 30;
        }

        int actualMinutes = totalWorkMinutes - breakMinutes;

        if (workDate.getDayOfWeek() == DayOfWeek.SUNDAY ||
                holidayService.isHoliday(workDate)) {
            holidayWorkMinutes = actualMinutes;
        } else {
            workMinutes = Math.min(actualMinutes, emp.getContractDailyWorkMinutes());
            overtimeWorkMinutes = Math.max(actualMinutes - workMinutes, 0);
        }
        return Map.of(
                "workMinutes", workMinutes,
                "overtimeWorkMinutes", overtimeWorkMinutes,
                "holidayWorkMinutes", holidayWorkMinutes,
                "deductionMinutes", deductionMinutes
        );
    }
}
