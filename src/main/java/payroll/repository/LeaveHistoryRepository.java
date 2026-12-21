package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import payroll.entity.LeaveHistory;

public interface LeaveHistoryRepository extends JpaRepository<LeaveHistory, Long>, JpaSpecificationExecutor<LeaveHistory> {
}
