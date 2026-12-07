package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import payroll.entity.UserHistory;

public interface UserHistoryRepository extends JpaRepository<UserHistory, Long>, JpaSpecificationExecutor<UserHistory> {
}
