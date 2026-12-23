package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.LeaveHistory;

public interface LeaveHistoryRepository extends JpaRepository<LeaveHistory, Long>, JpaSpecificationExecutor<LeaveHistory> {
    boolean existsByEmpIdAndYearAndMonthAndReason(@Param("empId") Long empId, @Param("year") int year,
                                                         @Param("month") int month, @Param("reason") String reason);
}
