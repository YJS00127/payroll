package payroll.leaveHistory;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import payroll.entity.Employee;
import payroll.entity.LeaveHistory;
import payroll.leaveHistory.dto.LeaveChangeDTO;
import payroll.leaveHistory.dto.LeaveHistoryResponseDTO;
import payroll.leaveHistory.dto.LeaveHistorySearchDTO;
import payroll.repository.EmployeeRepository;
import payroll.repository.LeaveHistoryRepository;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaveHistoryServiceImpl implements LeaveHistoryService{
    private final LeaveHistoryRepository leaveHistoryRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public Page<LeaveHistoryResponseDTO> findLeaveHistory(LeaveHistorySearchDTO searchDTO, Pageable pageable){
        Specification<LeaveHistory> spec = createSpec(searchDTO);

        return leaveHistoryRepository.findAll(spec, pageable)
                .map(leaveHistory -> {
                    Employee emp = employeeRepository.findById(leaveHistory.getEmpId())
                            .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사원입니다"));

                    List<LeaveChangeDTO> changes = new ArrayList<>();

                    if(leaveHistory.getPreviousTotalLeave() != leaveHistory.getCurrentTotalLeave()){
                        changes.add(new LeaveChangeDTO("TotalLeave", leaveHistory.getPreviousTotalLeave(), leaveHistory.getCurrentTotalLeave()));
                    }
                    if(leaveHistory.getPreviousAccruedLeave() != leaveHistory.getCurrentAccruedLeave()){
                        changes.add(new LeaveChangeDTO("AccruedLeave", leaveHistory.getPreviousAccruedLeave(), leaveHistory.getCurrentAccruedLeave()));
                    }
                    if(leaveHistory.getPreviousUsedLeave() != leaveHistory.getCurrentUsedLeave()){
                        changes.add(new LeaveChangeDTO("UsedLeave", leaveHistory.getPreviousUsedLeave(), leaveHistory.getCurrentUsedLeave()));
                    }

                    return new LeaveHistoryResponseDTO(leaveHistory, emp, changes);
                });
    }

    private Specification<LeaveHistory> createSpec(LeaveHistorySearchDTO searchDTO){
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Employee> emp = subquery.from(Employee.class);

            subquery.select(emp.get("id"))
                    .where(cb.equal(emp.get("deleteYn"), "N"));

            predicates.add(root.get("empId").in(subquery));

            if(StringUtils.hasText(searchDTO.getKeyword())){
                String keyword = "%" + searchDTO.getKeyword().trim() + "%";

                List<Long> empIds = employeeRepository.findIdsByNameOrCode(keyword);

                predicates.add(root.get("empId").in(empIds));
            }

            if(searchDTO.getYear() != null){
                predicates.add(cb.equal(root.get("year"), searchDTO.getYear()));
            }

            if(searchDTO.getMonth() != null){
                predicates.add(cb.equal(root.get("month"), searchDTO.getMonth()));
            }

            if(searchDTO.getActionType() != null){
                predicates.add(cb.equal(root.get("actionType"), searchDTO.getActionType()));
            }

            query.orderBy(
                    cb.desc(root.get("createdAt"))
            );

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
