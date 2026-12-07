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
import payroll.common.dto.ResultDTO;
import payroll.common.excel.ExcelRow;
import payroll.common.excel.ExcelService;
import payroll.common.excel.ExcelValidator;
import payroll.entity.Employee;
import payroll.entity.LeaveRecord;
import payroll.leave.dto.LeaveRequestDTO;
import payroll.leave.dto.LeaveResponseDTO;
import payroll.leave.dto.LeaveSearchDTO;
import payroll.leave.dto.LeaveUpdateRequestDTO;
import payroll.repository.EmployeeRepository;
import payroll.repository.LeaveRecordRepository;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LeaveServiceImpl implements LeaveService{

    private final LeaveRecordRepository leaveRecordRepository;
    private final EmployeeRepository employeeRepository;
    private final ExcelService excelService;
    private final ExcelValidator excelValidator;

    @Override
    public Page<LeaveResponseDTO> findLeaveAll(LeaveSearchDTO searchDTO,
                                                Pageable pageable){
        Specification<LeaveRecord> spec = createSpec(searchDTO);

        return leaveRecordRepository.findAll(spec, pageable)
                .map(leaveRecord -> {
                    Employee emp = employeeRepository.findById(leaveRecord.getEmpId())
                            .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다."));
                    String empCode = emp.getCode();
                    String empName = emp.getName();

                    return new LeaveResponseDTO(leaveRecord, empCode, empName);
                });
    }

    @Override
    public LeaveResponseDTO findLeaveById(Long id){
        LeaveRecord leaveRecord = leaveRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 휴가 정보입니다"));

        Employee emp = employeeRepository.findById(leaveRecord.getEmpId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

        return new LeaveResponseDTO(leaveRecord, emp.getCode(), emp.getName());
    }

    @Override
    public void downloadLeaveRecordExcel(HttpServletResponse response) throws IOException{
        List<String> headers = List.of("사원코드", "발생 휴가 수", "연도", "월");

        excelService.downloadExcel("휴가 등록", headers, response);
    }

    @Override
    @Transactional
    public ResultDTO saveLeave(LeaveRequestDTO requestDTO){
        Employee emp = employeeRepository.findByCode(requestDTO.getEmpCode())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다."));

        Long empId = emp.getId();

        LocalDate requestDate = LocalDate.of(requestDTO.getYear(), requestDTO.getMonth(), 1);
        LocalDate previousDate = requestDate.minusMonths(1);
        LocalDate oneYearDate = emp.getJoiningDate().plusYears(1);

        boolean isFirstYear = previousDate.getYear() == oneYearDate.getYear() && previousDate.getMonthValue() == oneYearDate.getMonthValue();

        boolean isYearEnd = requestDTO.getMonth() == 1 && !requestDate.isBefore(oneYearDate);

        double carriedLeave = 0;

        if(!isFirstYear && !isYearEnd){
            carriedLeave = leaveRecordRepository.findRemainingLeaveByEmpIdAndYearAndMonth(empId, previousDate.getYear(), previousDate.getMonthValue())
                    .orElse(0.0);
        }

        LeaveRecord leaveRecord = requestDTO.toEntity(empId, carriedLeave);

        leaveRecordRepository.save(leaveRecord);

        return new ResultDTO("success", "휴가 정보 저장 성공");
    }

    @Override
    @Transactional
    public ResultDTO uploadLeaveRecordExcel(MultipartFile file) throws IOException{
        List<String> headers = List.of("사원코드", "발생 휴가 수", "연도", "월");

        List<ExcelRow> rows = excelService.readExcel(file, headers);

        if(rows.isEmpty()){
            throw new IllegalArgumentException("등록할 휴가 정보가 없습니다");
        }

        for(ExcelRow row:rows){
            int rowNum = row.getRowNum();

            try{
                List<String> v = row.getValues();

                LeaveRequestDTO dto = new LeaveRequestDTO();

                dto.setEmpCode(v.get(0));
                dto.setAccruedLeave(Integer.parseInt(v.get(1)));
                dto.setYear(Integer.parseInt(v.get(2)));
                dto.setMonth(Integer.parseInt(v.get(3)));

                excelValidator.validateDTO(dto);

                saveLeave(dto);
            } catch(IllegalArgumentException e){
                throw new IllegalArgumentException(rowNum + "행: " + e.getMessage());
            }
        }
        return new ResultDTO("success", "휴가 " + rows.size() + "개 등록 성공");
    }

    @Override
    @Transactional
    public ResultDTO updateLeave(Long id, LeaveUpdateRequestDTO requestDTO){
        LeaveRecord leaveRecord = leaveRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("사원에 대한 휴가 정보가 존재하지 않습니다."));

        if(leaveRecord.getAccruedLeave() != requestDTO.getAccruedLeave() &&
                leaveRecord.getTotalLeave() + requestDTO.getAccruedLeave() != requestDTO.getTotalLeave()){
            leaveRecord.update(requestDTO);
        }
        else{
            leaveRecord.update(requestDTO);
        }

        return new ResultDTO("success", "휴가 정보 수정 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteLeave(Long id){
        LeaveRecord leaveRecord = leaveRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 휴가 정보입니다"));

        leaveRecord.delete();

        return new ResultDTO("success", "휴가 정보 삭제 성공");
    }

    @Override
    @Transactional
    public ResultDTO deleteSelectedLeave(List<Long> ids){
        List<LeaveRecord> leaveRecords = leaveRecordRepository.findAllById(ids);

        if(leaveRecords.size() != Set.copyOf(ids).size() &&
        leaveRecords.stream().allMatch(record -> record.getDeleteYn().equals("Y"))){
            throw new IllegalArgumentException("존재하지 않는 휴가 정보가 포함되어 있습니다");
        }
        leaveRecords.forEach(LeaveRecord::delete);

        return new ResultDTO("success", "휴가 정보 "+ ids.size() + "개 삭제 성공");
    }


    public Specification<LeaveRecord> createSpec(LeaveSearchDTO searchDTO){
        return(root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Employee> emp = subquery.from(Employee.class);

            subquery.select(emp.get("id"))
                            .where(cb.equal(emp.get("deleteYn"), "N"));

            predicates.add(root.get("empId").in(subquery));

            predicates.add(cb.equal(root.get("deleteYn"), "N"));

            if(StringUtils.hasText(searchDTO.getKeyword())){
                Long empId = employeeRepository.findIdByNameOrCode(searchDTO.getKeyword())
                                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));
                predicates.add(cb.equal(root.get("empId"), empId));
            }
            if(searchDTO.getYear() != null){
                predicates.add(cb.equal(root.get("year"), searchDTO.getYear()));
            }
            if(searchDTO.getMonth() != null){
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
}
