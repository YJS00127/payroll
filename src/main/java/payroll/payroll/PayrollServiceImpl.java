package payroll.payroll;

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
import payroll.common.pdf.PdfService;
import payroll.entity.*;
import payroll.holiday.HolidayService;
import payroll.payroll.dto.*;
import payroll.repository.*;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PayrollServiceImpl implements PayrollService {

    private final PayrollHistoryRepository payrollHistoryRepository;
    private final EmployeeRepository employeeRepository;
    private final WorkHistoryRepository workHistoryRepository;
    private final LeaveRecordRepository leaveRecordRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final InsuranceRateHistoryRepository insuranceRateHistoryRepository;
    private final LeaveUsageRepository leaveUsageRepository;
    private final DepartmentRepository departmentRepository;
    private final HolidayService holidayService;
    private final ExcelService excelService;
    private final ExcelValidator excelValidator;
    private final PdfService pdfService;

    @Override
    public Page<PayrollResponseDTO> findPayroll(PayrollSearchDTO searchDTO,
                                                Pageable pageable) {
        Specification<PayrollHistory> spec = createSpec(searchDTO);

        return payrollHistoryRepository.findAll(spec, pageable)
                .map(payrollHistory -> {
                    Employee emp = employeeRepository.findById(payrollHistory.getEmpId())
                            .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

                    return new PayrollResponseDTO(payrollHistory, emp);
                });
    }

    @Override
    public PayrollResponseDTO findPayrollById(Long id) {
        PayrollHistory payroll = payrollHistoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 급여 정보입니다"));

        Employee emp = employeeRepository.findById(payroll.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        return new PayrollResponseDTO(payroll, emp);
    }

    @Override
    public PayslipPDFResponseDTO findPayslipDataById(Long id) {
        PayrollHistory payroll = payrollHistoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 급여 정보입니다"));

        if("Y".equals(payroll.getDeleteYn())) {
            throw new IllegalArgumentException("삭제된 급여 내역은 출력할 수 없습니다");
        }

        Employee emp = employeeRepository.findById(payroll.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        String deptName = departmentRepository.findNameById(emp.getDeptId());

        WorkHistory workHistory = workHistoryRepository.findByEmpIdAndYearAndMonth(emp.getId(), payroll.getYear(), payroll.getMonth())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 근무 기록입니다"));

        int year = payroll.getYear();
        int month = payroll.getMonth();

        InsuranceRateHistory insuranceRate = insuranceRateHistoryRepository.findInsuranceRate(LocalDate.of(year, month, 1))
                .orElseThrow(() -> new IllegalArgumentException("다시 시도해주세요"));

        return new PayslipPDFResponseDTO(
                new PayrollResponseDTO(payroll, emp),
                emp, workHistory,
                insuranceRate, deptName,
                calcPensionBase(emp, year, month), calcHealthBase(emp, year, month ,
                emp.getJoiningDate()), isRetirement(emp.getRetirementDate(),
                year, month));
    }

    @Override
    public void downloadPayrollExcel(String yearMonth, HttpServletResponse response){

        YearMonth targetMonth;

        try {
            targetMonth = YearMonth.parse(yearMonth);
        } catch (DateTimeException e){
            throw new IllegalArgumentException("올바른 연월을 선택해주세요");
        }

        int year = targetMonth.getYear();
        int month = targetMonth.getMonthValue();

        LocalDate startDate = targetMonth.atDay(1);
        LocalDate endDate = targetMonth.atEndOfMonth();

        List<Employee> employees = employeeRepository.findNotInsertPayrollEmployees(year, month, startDate, endDate);

        if(employees.isEmpty()) {
            throw new IllegalArgumentException("등록할 급여 대상 사원이 없습니다");
        }
        
        List<String> headers = List.of(
                "사원코드", "사원명", "연도", "월", "전월소급분", "미지급수당", "미지급수당 사유",
                "식대", "기타수당", "퇴직정산소득세", "소득세"
        );

        List<List<String>> rows = new ArrayList<>();

        for(Employee emp : employees){
            rows.add(List.of(
                    emp.getCode(), emp.getName(), String.valueOf(year), String.format("%02d", month),
                    "", "", "", "", "", "", ""
                    ));
        }

        excelService.downloadExcel("급여대장", headers, rows, response);
    }

    @Override
    @Transactional
    public ResultDTO savePayroll(PayrollRequestDTO requestDTO) {

        PayrollHistory payroll = createPayrollHistory(requestDTO);

        payrollHistoryRepository.save(payroll);

        return new ResultDTO("success", "급여 정보 저장 성공");
    }

    @Override
    @Transactional
    public ResultDTO uploadPayrollExcel(MultipartFile file){
        List<String> headers = List.of(
                "사원코드", "사원명", "연도", "월", "전월소급분", "미지급수당", "미지급수당 사유",
                "식대", "기타수당", "퇴직정산소득세", "소득세");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("등록할 급여 정보가 없습니다");
        }

        List<PayrollHistory> payrolls = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        Set<String> payrollKeys = new HashSet<>();

        String targetYearMonth = null;

        for (ExcelRow row : rows) {
            int rowNum = row.getRowNum();

            try {
                List<String> v = row.getValues();

                PayrollRequestDTO dto = PayrollRequestDTO.builder()
                        .empCode(v.get(0))
                        .yearMonth(v.get(2) + "-" + v.get(3))
                        .retroactivePay(Integer.parseInt(v.get(4)))
                        .unpaidAllowance(Integer.parseInt(v.get(5)))
                        .unpaidAllowanceReason(v.get(6))
                        .dailyMealAllowance(Integer.parseInt(v.get(7)))
                        .otherAllowance(Integer.parseInt(v.get(8)))
                        .retirementIncomeTax(Integer.parseInt(v.get(9)))
                        .incomeTax(Integer.parseInt(v.get(10)))
                        .build();

                excelValidator.validateDTO(dto);

                // 동일한 산정연월인지 확인
                if (targetYearMonth == null) {
                    targetYearMonth = dto.getYearMonth();
                }

                if (!targetYearMonth.equals(dto.getYearMonth())) {
                    throw new IllegalArgumentException("산정연월이 일치하지 않습니다");
                }

                // 엑셀 내부 중복 검증
                String key = dto.getEmpCode() + "-" + dto.getYearMonth();

                if (!payrollKeys.add(key)) {
                    throw new IllegalArgumentException("엑셀 내 중복된 급여 기록입니다");
                }

                // 급여 검증 및 생성
                PayrollHistory payroll = createPayrollHistory(dto);

                payrolls.add(payroll);

            } catch (NumberFormatException e) {
                errors.add(rowNum + "행: 숫자 입력 항목을 확인해주세요");

            } catch (IllegalArgumentException | EntityNotFoundException | EntityExistsException e) {
                errors.add(rowNum + "행: " + e.getMessage());
            }
        }
            // 전체 오류 반환
            if (!errors.isEmpty()) {
                throw new IllegalArgumentException(String.join("\n", errors));
            }

            // 오류가 없는 경우에만 전체 저장
            payrollHistoryRepository.saveAll(payrolls);

            return new ResultDTO("success", "급여 " + payrolls.size() + "건 저장 완료");
    }

    @Override
    @Transactional
    public ResultDTO updatePayroll(PayrollRequestDTO requestDTO, Long id) {
        Employee emp = employeeRepository.findByCode(requestDTO.getEmpCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));
        PayrollHistory payroll = payrollHistoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 급여 기록입니다"));

        // 지급항목
        PayrollHistoryPaymentDTO payment = calculatePayment(requestDTO, emp, payroll);
        // 급여합계
        int grossSalary = payment.grossSalary();
        // 공제항목
        PayrollHistoryDeductionDTO deduction = calculateDeduction(requestDTO, grossSalary, emp);
        // 공제합계
        int totalDeduction = deduction.totalDeduction();
        int netSalary = grossSalary - totalDeduction;

        payroll.update(payment, deduction, grossSalary, totalDeduction, netSalary);

        return new ResultDTO("success", "급여 정보 수정 성공");
    }

    @Override
    @Transactional
    public ResultDTO deletePayroll(Long id) {
        PayrollHistory payroll = payrollHistoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 급여 정보입니다"));

        payroll.delete();

        return new ResultDTO("success", "급여 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteSelectedPayroll(List<Long> ids) {
        for (Long id:ids){
            deletePayroll(id);
        }

        return new ResultDTO("success", "급여 " + ids.size() + "건 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO recalculation(List<Long> ids){
        List<PayrollHistory> payrolls = payrollHistoryRepository.findByIdsOrderByDate(ids);

        if(payrolls.size() != ids.stream().distinct().count()){
            throw new IllegalArgumentException("존재하지 않거나 삭제된 급여 정보가 포함되어 있습니다");
        }

        for(PayrollHistory payroll : payrolls){
            System.out.println("급여 확정일: " + payroll.getConfirmedAt());
            if(payroll.getConfirmedAt() != null){
                throw new IllegalArgumentException("확정된 급여는 재집계 할 수 없습니다");
            }

            String empCode = employeeRepository.findCodeById(payroll.getEmpId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

            PayrollRequestDTO requestDTO = PayrollRequestDTO.builder()
                    .empCode(empCode)
                    .yearMonth(payroll.getYear() + "-" + payroll.getMonth())
                    .retroactivePay(payroll.getRetroactivePay())
                    .unpaidAllowance(payroll.getUnpaidAllowance())
                    .unpaidAllowanceReason(payroll.getUnpaidAllowanceReason())
                    .dailyMealAllowance(payroll.getDailyMealAllowance())
                    .otherAllowance(payroll.getOtherAllowance())
                    .retirementIncomeTax(payroll.getRetirementIncomeTax())
                    .incomeTax(payroll.getIncomeTax())
                    .build();

            updatePayroll(requestDTO, payroll.getId());
        }
        return new ResultDTO("success", "급여 " + ids.size() + "건 재집계 완료");
    }

    @Override
    @Transactional
    public byte[] createPayslipPdf(List<Long> ids){
        if(ids == null || ids.isEmpty()){
            throw new IllegalArgumentException("선택된 급여내역이 없습니다");
        }

        List<PayslipPDFResponseDTO> payslips = ids.stream()
                .map(id -> {
                    PayslipPDFResponseDTO payslip = findPayslipDataById(id);
                    if (payslip.getPayroll().getPaymentDate() == null) {
                        throw new IllegalArgumentException("지급 확정되지 않은 급여내역이 포함되어 있습니다");
                    }
                    return payslip;
                })
                .toList();

        Map<String, Object> data = Map.of("payslips", payslips);

        return pdfService.createPdf("payslip-pdf", data);
    }


    private PayrollHistory createPayrollHistory(PayrollRequestDTO requestDTO) {

        Employee emp = employeeRepository.findByCode(requestDTO.getEmpCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        if (payrollHistoryRepository.existsByEmpIdAndYearAndMonth(emp.getId(), requestDTO.getYear(), requestDTO.getMonth())) {
            throw new EntityExistsException("이미 존재하는 급여 기록입니다");
        }

        LocalDate retirementDate = emp.getRetirementDate();

        LocalDate requestDate = LocalDate.of(requestDTO.getYear(), requestDTO.getMonth(), 1);

        if (retirementDate != null && requestDate.isAfter(retirementDate)) {
            throw new IllegalArgumentException("퇴사 이후의 급여는 생성할 수 없습니다");
        }

        // 시급
        int hourlyWage = emp.getHourlyWage();
        // 지급항목
        PayrollHistoryPaymentDTO payment = calculatePayment(requestDTO, emp, null);
        // 급여합계
        int grossSalary = payment.grossSalary();
        // 공제항목
        PayrollHistoryDeductionDTO deduction = calculateDeduction(requestDTO, grossSalary, emp);
        // 공제합계
        int totalDeduction = deduction.totalDeduction();
        // 실수령액
        int netSalary = grossSalary - totalDeduction;

        return PayrollHistory.builder()
                .empId(emp.getId()).hourlyWage(hourlyWage)
                .basicSalary(payment.getBasicSalary()).weeklyHolidayPay(payment.getWeeklyHolidayPay())
                .retroactivePay(payment.getRetroactivePay()).deductionAmount(payment.getDeductionAmount())
                .monthlyLeavePay(payment.getMonthlyLeavePay()).dailyMealAllowance(payment.getDailyMealAllowance())
                .overtimePay(payment.getOverTimePay()).unpaidAllowance(payment.getUnpaidAllowance())
                .unpaidAllowanceReason(payment.getUnpaidAllowanceReason()).otherAllowance(payment.getOtherAllowance())
                .holidayWorkPay(payment.getHolidayWorkPay())
                .nationalPension(deduction.getNationalPension()).healthInsurance(deduction.getHealthInsurance())
                .longTermCareInsurance(deduction.getLongTermCareInsurance()).employmentInsurance(deduction.getEmploymentInsurance())
                .healthInsuranceAdjustment(deduction.getHealthInsuranceAdjustment()).longTermCareAdjustment(deduction.getLongTermCareAdjustment())
                .retirementIncomeTax(deduction.getRetirementIncomeTax()).retirementLocalIncomeTax(deduction.getRetirementLocalIncomeTax())
                .incomeTax(deduction.getIncomeTax()).localIncomeTax(deduction.getLocalIncomeTax())
                .grossSalary(grossSalary).totalDeduction(totalDeduction).netSalary(netSalary)
                .year(requestDTO.getYear()).month(requestDTO.getMonth())
                .build();
    }

    private boolean isRetirement(LocalDate retirementDate,int year, int month){
        if(retirementDate == null){
            return false;
        }
        int retirementYear = retirementDate.getYear();
        int retirementMonth = retirementDate.getMonthValue();

        return retirementYear == year && retirementMonth == month;
    }

    private Specification<PayrollHistory> createSpec(PayrollSearchDTO searchDTO) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Employee> emp = subquery.from(Employee.class);

            subquery.select(emp.get("id"))
                            .where(cb.equal(emp.get("deleteYn"), "N"));

            predicates.add(root.get("empId").in(subquery));

            predicates.add(cb.equal(root.get("deleteYn"), "N"));

            if(StringUtils.hasText(searchDTO.getKeyword())) {
                String keyword = "%" + searchDTO.getKeyword() + "%";

                List<Long> empIds = employeeRepository.findIdsByNameOrCode(keyword);

                predicates.add(root.get("empId").in(empIds));
            }

            if(searchDTO.getYear() != null) {
                predicates.add(cb.equal(root.get("year"), searchDTO.getYear()));
            }

            if(searchDTO.getMonth() != null) {
                predicates.add(cb.equal(root.get("month"), searchDTO.getMonth()));
            }

            if(StringUtils.hasText(searchDTO.getConfirmed())){
                String confirmed = searchDTO.getConfirmed();
                if(confirmed.equals("확정")){
                    predicates.add(cb.isNotNull(root.get("confirmedAt")));
                }
                if(confirmed.equals("미확정")){
                    predicates.add(cb.isNull(root.get("confirmedAt")));
                }
            }

            query.orderBy(
                    cb.desc(root.get("year")),
                    cb.desc(root.get("month")),
                    cb.asc(root.get("empId"))
            );

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    // 지급항목 계산
    private PayrollHistoryPaymentDTO calculatePayment(PayrollRequestDTO requestDTO, Employee emp, PayrollHistory payroll) {
        Long empId = emp.getId();

        int year = requestDTO.getYear();
        int month = requestDTO.getMonth();
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        // 특정 사원의 특정 달 근로 정보 (총 근로시간, 총 근로일, 주차일수, 주차시간 등)
        WorkHistory workHistory = workHistoryRepository.findByEmpIdAndYearAndMonth(empId, year, month)
                .orElseThrow(() -> new EntityNotFoundException(year + "년 " + month + "월" + "에 근무기록이 존재하지 않습니다"));

        // 휴일 근로 수당 계산을 위한 특정 사원, 특정 달의 일단위 근로 정보
        List<AttendanceRecord> attendance = attendanceRecordRepository.findByEmpIdPeriod(empId, start, end);

        int hourlyWage = payroll == null ? emp.getHourlyWage() : payroll.getHourlyWage();
        int contractDailyMinutes = emp.getContractDailyWorkMinutes();
        int totalWorkMinutes = workHistory.getTotalWorkMinutes();
        int totalWorkDays = workHistory.getWorkDays();
        int weeklyHolidayDays = workHistory.getWeeklyHolidayDays();

        LocalDate joiningDate = emp.getJoiningDate();

        int holidayMinutes = 0;

        JsonNode holidays = holidayService.getHolidays(year, month)
                .path("response")
                .path("body")
                .path("items")
                .path("item");

        List<JsonNode> holidayList = new ArrayList<>();

        if(holidays.isArray()){
            holidays.forEach(holidayList::add);
        } else if(holidays.isObject()){
            holidayList.add(holidays);
        }

        // 평일 공휴일 존재할 시 일당 추가
        for (JsonNode holiday : holidayList) {
            LocalDate holidayDate = LocalDate.parse(
                    holiday.path("locdate").asString(),
                    DateTimeFormatter.BASIC_ISO_DATE
            );
            if (holidayDate.getDayOfWeek() != DayOfWeek.SATURDAY &&
                    holidayDate.getDayOfWeek() != DayOfWeek.SUNDAY &&
                    !holidayDate.isBefore(joiningDate) &&
                    (emp.getRetirementDate() == null || !holidayDate.isAfter(emp.getRetirementDate()))) {
                holidayMinutes += emp.getContractDailyWorkMinutes();
            }
        }

        List<LeaveDate> leaveDates = leaveUsageRepository.findLeave(empId, start, end)
                .stream()
                .flatMap(leave -> leave.getStartDate()
                        .datesUntil(leave.getEndDate().plusDays(1))
                        .map(date -> new LeaveDate(date, leave.getLeaveType())))
                .filter(leave -> !holidayService.isHoliday(leave.date))
                .filter(leave -> leave.date.getDayOfWeek() != DayOfWeek.SATURDAY)
                .filter(leave -> leave.date.getDayOfWeek() != DayOfWeek.SUNDAY)
                .toList();

        int leaveMinutes = leaveDates.stream()
                .mapToInt(leave -> {
                    if (leave.leaveType.equals("휴가")) {
                        return emp.getContractDailyWorkMinutes();
                    } else if (leave.leaveType.equals("반차")) {
                        return 300;
                    } else {
                        return 120;
                    }
                }).sum();

        // 기본급
        int basicSalary = ((totalWorkMinutes + leaveMinutes + holidayMinutes) * hourlyWage) / 60;
        // 주차수당
        int weeklyHolidayPay = (weeklyHolidayDays * hourlyWage * contractDailyMinutes) / 60;
        // 전월소급분
        int retroactivePay = requestDTO.getRetroactivePay();

        // 월차수당
        int monthlyLeavePay = 0;

        LocalDate previousMonthDate = start.minusMonths(1);
        LocalDate retirementDate = emp.getRetirementDate();

        YearMonth requestMonth = YearMonth.from(start);
        YearMonth oneYearMonth = YearMonth.from(emp.getJoiningDate().plusYears(1));

        boolean isFirstYear = requestMonth.equals(oneYearMonth);

        boolean isYearEnd = month == 12
                && !requestMonth.isBefore(oneYearMonth);

        boolean isRetirementMonth = isRetirement(retirementDate, year, month);

        // 입사 1주년 휴가 정산
        if (isFirstYear) {
            YearMonth resetMonth = LeavePeriod.getLeaveResetMonth(emp, previousMonthDate);

            double remainingLeave = leaveRecordRepository.findRecentLeaveRecord(
                            empId,
                            resetMonth.getYear(), resetMonth.getMonthValue(),
                            previousMonthDate.getYear(), previousMonthDate.getMonthValue())
                    .map(LeaveRecord::getRemainingLeave)
                    .orElseThrow(() -> new EntityNotFoundException(
                            "입사 1주년 정산 대상 휴가 정보가 없습니다"));

            monthlyLeavePay += (int)(remainingLeave * hourlyWage * contractDailyMinutes / 60);
        }

        // 신년 휴가 정산 또는 퇴직 당월 휴가 정산
        if (isYearEnd || isRetirementMonth) {
            YearMonth resetMonth = LeavePeriod.getLeaveResetMonth(emp, start);

            double remainingLeave = leaveRecordRepository.findRecentLeaveRecord(
                            empId,
                            resetMonth.getYear(), resetMonth.getMonthValue(),
                            year, month)
                    .map(LeaveRecord::getRemainingLeave)
                    .orElseThrow(() -> new EntityNotFoundException(
                            "정산 대상 휴가 정보가 없습니다"));

            monthlyLeavePay += (int)(remainingLeave * hourlyWage * contractDailyMinutes / 60);
        }

        // 식대
        int dailyMealAllowance = requestDTO.getDailyMealAllowance();
        int mealAllowance = requestDTO.getDailyMealAllowance() * totalWorkDays;
        // 연장근로수당
        int overtimePay = (int) (workHistory.getOvertimeWorkMinutes() * hourlyWage * 1.5 / 60);
        // 미지급수당
        int unpaidAllowance = requestDTO.getUnpaidAllowance();
        // 미지급수당 사유
        validUnpaidAllowance(unpaidAllowance, requestDTO.getUnpaidAllowanceReason());
        String unpaidAllowanceReason = requestDTO.getUnpaidAllowanceReason();
        // 기타수당
        int otherAllowance = requestDTO.getOtherAllowance();
        // 휴일근로수당
        int holidayWorkPay = attendance.stream()
                .mapToInt(record -> {
                    int minutes = record.getHolidayWorkMinutes();

                    int normalMinutes = Math.min(minutes, emp.getContractDailyWorkMinutes());
                    int overtimeWorkMinutes = Math.max(minutes - emp.getContractDailyWorkMinutes(), 0);

                    return (int) (normalMinutes * hourlyWage * 1.5 / 60) +
                            (overtimeWorkMinutes * hourlyWage * 2 / 60);
                }).sum();

        return PayrollHistoryPaymentDTO.builder()
                .basicSalary(basicSalary)
                .weeklyHolidayPay(weeklyHolidayPay)
                .monthlyLeavePay(monthlyLeavePay)
                .overTimePay(overtimePay)
                .holidayWorkPay(holidayWorkPay)
                .dailyMealAllowance(dailyMealAllowance)
                .mealAllowance(mealAllowance)
                .retroactivePay(retroactivePay)
                .unpaidAllowance(unpaidAllowance)
                .unpaidAllowanceReason(unpaidAllowanceReason)
                .otherAllowance(otherAllowance)
                .build();
    }


    // 미지급수당 사유 검증
    private void validUnpaidAllowance(int unpaidAllowance, String reason) {
        if (unpaidAllowance == 0 && StringUtils.hasText(reason)) {
            throw new IllegalArgumentException("미지급 수당이 없으면 사유 입력이 불가능합니다");
        }
        if (unpaidAllowance > 0 && !StringUtils.hasText(reason)) {
            throw new IllegalArgumentException("미지급 수당 사유를 입력해주세요");
        }
    }

    // 공제항목 계산
    private PayrollHistoryDeductionDTO calculateDeduction(PayrollRequestDTO requestDTO, int grossSalary, Employee emp) {
        LocalDate date = LocalDate.of(requestDTO.getYear(), requestDTO.getMonth(), 15);

        InsuranceRateHistory insuranceRate = insuranceRateHistoryRepository.findInsuranceRate(date)
                .orElseThrow(() -> new EntityNotFoundException("해당 조건의 공제율이 없습니다"));

        // 국민연금 공제 비율
        BigDecimal nationalPensionRate = insuranceRate.getNationalPensionRate();
        // 건강보험 공제 비율
        BigDecimal healthInsuranceRate = insuranceRate.getHealthInsuranceRate();
        // 노인장기요양 공제 비율
        BigDecimal longTermCareInsuranceRate = insuranceRate.getLongTermCareInsuranceRate();
        // 고용보험 공제 비율
        BigDecimal employmentInsuranceRate = insuranceRate.getEmploymentInsuranceRate();
        // 주민세 공제 비율
        BigDecimal localIncomeTaxRate = insuranceRate.getLocalIncomeTaxRate();

        Long empId = emp.getId();
        LocalDate joiningDate = emp.getJoiningDate();

        // 출력될 급여명세서 해
        int year = requestDTO.getYear();
        int month = requestDTO.getMonth();

        // 기준소득월액
        int nationalPensionBase = calcPensionBase(emp, year, month);
        if(nationalPensionBase == 0){
            nationalPensionBase = emp.getInitialMonthlyIncome();
        }
        // 건강보험 계산
        int healthInsuranceBase = calcHealthBase(emp, year, month, joiningDate);
        if(healthInsuranceBase == 0){
            healthInsuranceBase = emp.getInitialMonthlyIncome();
        }

        // 건강보험정산
        int healthAdjustment = 0;

        // 정기 건강보험 정산
        if(month == 4){
            healthAdjustment = calcHealthAdjustment(
                    emp, year, month, false, 0, 0);
        }

        // 퇴직 건강보험 정산
        if(isRetirement(emp.getRetirementDate(), year, month)){
            healthAdjustment += calcHealthAdjustment(
                    emp, year, month, true, grossSalary,
                    floorUnderTen(healthInsuranceBase, healthInsuranceRate));
        }

        // 국민연금 계산
        int nationalPension = floorUnderTen(nationalPensionBase, nationalPensionRate);
        // 건강보험 계산 (계약직평균급여 * 건강보험 공제 비율)
        int healthInsurance = floorUnderTen(healthInsuranceBase, healthInsuranceRate);
        // 노인장기요양 계산 (건강보험 공제금 * 노인장기요양 공제 비율)
        int longTermCareInsurance = floorUnderTen(healthInsurance, longTermCareInsuranceRate);
        // 고용보험 계산 (급여합계 * 고용보험 공제 비율)
        int employmentInsurance = floorUnderTen(grossSalary, employmentInsuranceRate);
        // 건강보험정산
        int healthInsuranceAdjustment = healthAdjustment;
        // 요양보험정산 계산 (건강보험정산 * 노양장기요양 공제 비율)
        int longTermCareAdjustment = floorUnderTen(healthInsuranceAdjustment, longTermCareInsuranceRate);
        // 퇴직정산소득세
        int retirementIncomeTax = requestDTO.getRetirementIncomeTax();
        // 퇴직정산주민세
        int retirementLocalIncomeTax = floorUnderTen(retirementIncomeTax, localIncomeTaxRate);
        // 소득세
        int incomeTax = requestDTO.getIncomeTax();
        // 주민세 (소득세 * 주민세 공제 비율)
        int localIncomeTax = floorUnderTen(incomeTax, localIncomeTaxRate);

        return PayrollHistoryDeductionDTO.builder()
                .nationalPension(nationalPension)
                .healthInsurance(healthInsurance)
                .longTermCareInsurance(longTermCareInsurance)
                .employmentInsurance(employmentInsurance)
                .healthInsuranceAdjustment(healthInsuranceAdjustment)
                .longTermCareAdjustment(longTermCareAdjustment)
                .retirementIncomeTax(retirementIncomeTax)
                .retirementLocalIncomeTax(retirementLocalIncomeTax)
                .incomeTax(incomeTax)
                .localIncomeTax(localIncomeTax)
                .build();
    }

    // 공제액 계산 10원 미만 삭제
    private int floorUnderTen(int amount, BigDecimal rate) {
        rate = rate.divide(BigDecimal.valueOf(100));
        return BigDecimal.valueOf(amount)
                .multiply(rate)
                .divideToIntegralValue(BigDecimal.TEN)
                .intValue() * 10;
    }

    private int calcPensionBase(Employee emp, int year, int month) {
        int pensionYear = month >= 7 ? year - 1 : year - 2;

        // 소득 총액
        int totalBase = payrollHistoryRepository.sumYearGrossSalary(emp.getId(), pensionYear)
                .orElse(0);
        if (totalBase == 0) {
            return 0;
        }

        // 기준소득월액(국민연금) : 소득총액 / 재직일수 x 30
        return (int) (totalBase * 30L / employmentDays(pensionYear, emp) / 1000 * 1000);
    }

    // 재직일수
    private int employmentDays(int pensionYear, Employee emp) {
        LocalDate startDate = LocalDate.of(pensionYear, 1, 1);
        LocalDate endDate = LocalDate.of(pensionYear, 12, 31);
        LocalDate joiningDate = emp.getJoiningDate();

        if (joiningDate.isAfter(startDate)) {
            startDate = joiningDate;
        }

        return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    // 건강보험 계산 함수
    private int calcHealthBase(Employee emp, int year, int month, LocalDate joiningDate) {
        Long empId = emp.getId();
        int healthYear = month >= 4 ? year - 1 : year - 2;

        if (joiningDate.isAfter(LocalDate.of(healthYear, 12, 1))) {
            return 0;
        }

        int totalSalary = payrollHistoryRepository.sumYearGrossSalary(empId, healthYear)
                .orElse(0);
        if (totalSalary == 0) {
            return 0;
        }

        LocalDate start = LocalDate.of(healthYear, 1, 1);
        LocalDate end = LocalDate.of(healthYear, 12, 31);

        LocalDate workStart = joiningDate.isAfter(start)
                ? joiningDate : start;

        LocalDate retirementDate = emp.getRetirementDate();

        LocalDate workEnd = retirementDate != null && retirementDate.isBefore(end)
                ? retirementDate : end;

        if (workStart.isAfter(workEnd)) {
            throw new IllegalArgumentException("해당 연도의 근무 기록이 없습니다");
        }

        int workMonths = workEnd.getMonthValue() - workStart.getMonthValue() + 1;

        return totalSalary / workMonths;
    }

    // 건강보험 정산 (퇴직정산 포함)
    private int calcHealthAdjustment(
            Employee emp, int year, int month,
            boolean isRetirement, int grossSalary, int healthInsurance){

        Long empId = emp.getId();
        LocalDate joiningDate = emp.getJoiningDate();
        LocalDate retirementDate = emp.getRetirementDate();

        // 정산 대상 연월
        int baseYear = isRetirement ? year : year - 1;
        int baseMonth = isRetirement ? month : 12;

        LocalDate startYear = LocalDate.of(baseYear, 1, 1);
        LocalDate endDate = LocalDate.of(baseYear, baseMonth, 1);
        endDate = endDate.withDayOfMonth(endDate.lengthOfMonth());

        // 근무 시작일
        LocalDate workStart = joiningDate.isAfter(startYear)
                ? joiningDate : startYear;

        // 마지막 근무일
        LocalDate workEnd = retirementDate != null && retirementDate.isBefore(endDate)
                ? retirementDate : endDate;


        // 4월 전에 입사 시 해당연도 4월엔 건강보험정산 발생 X
        if(workStart.isAfter(workEnd)){
            return 0;
        }

        // 근무 개월 수
        int workMonths = workEnd.getMonthValue() - workStart.getMonthValue() + 1;

        // 급여 조회
        int searchMonth = isRetirement ? baseMonth-1 : baseMonth;

        List<PayrollHistory> payrolls = payrollHistoryRepository
                .findPayrollForAdjustment(empId, baseYear, searchMonth);

        // 보수총액
        int totalSalary = payrolls.stream()
                .mapToInt(PayrollHistory::getGrossSalary)
                .sum();

        // 기존 건강보험 공제금 합계
        int previousSumHealthInsurance = payrolls.stream()
                .mapToInt(PayrollHistory::getHealthInsurance)
                .sum();

        // 퇴직정산 시 당월 급여 및 건강보험료 포함
        if(isRetirement){
            totalSalary += grossSalary;
            previousSumHealthInsurance += healthInsurance;
        }

        // 정산 보수월액
        int healthAdjustmentBase = totalSalary / workMonths;

        // 보험료 부과 시작일
        LocalDate insuranceStart = joiningDate.getDayOfMonth() == 1
                ? joiningDate
                : joiningDate.plusMonths(1).withDayOfMonth(1);

        if(insuranceStart.isBefore(startYear)){
            insuranceStart = startYear;
        }

        if(insuranceStart.isAfter(workEnd)){
            return 0;
        }

        // 보험료 부과 개월 수
        int insuranceMonths = workEnd.getMonthValue() - insuranceStart.getMonthValue() + 1;

        LocalDate insuranceRateDate = LocalDate.of(baseYear, baseMonth, 1);
        insuranceRateDate = insuranceRateDate.withDayOfMonth(insuranceRateDate.lengthOfMonth());

        // 건강보험 공제율
        BigDecimal healthInsuranceRate = insuranceRateHistoryRepository
                .findInsuranceRate(insuranceRateDate)
                .orElseThrow(() -> new EntityNotFoundException("정산 대상 공제율이 없습니다"))
                .getHealthInsuranceRate();

        // 재산정 건강보험료 합계
        int newSumHealthInsurance =
                floorUnderTen(healthAdjustmentBase, healthInsuranceRate) * insuranceMonths;

        return newSumHealthInsurance - previousSumHealthInsurance;
    }

    private record LeaveDate(LocalDate date, String leaveType) {}

}
