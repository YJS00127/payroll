package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import payroll.entity.LoginHistory;

public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Long> {
}
