package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.UserHistory;

import java.util.List;

public interface UserHistoryRepository extends JpaRepository<UserHistory, Long>, JpaSpecificationExecutor<UserHistory> {
    @Query("SELECT u.id FROM UserHistory u WHERE u.userId LIKE :userId")
    List<Long> findIdsByUserId(@Param("userId") String userId);
}
