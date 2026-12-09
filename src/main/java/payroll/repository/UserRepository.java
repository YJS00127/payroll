package payroll.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    @Query("SELECT u FROM User u WHERE u.userId = :userId AND u.deleteYn = 'N'")
    Optional<User> findByUserIdAndDeleteYn(@Param("userId") String userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.userId = :userId AND u.deleteYn = 'N'")
    Optional<User> findUserForUpdate(@Param("userId") String userId);

    @Query("SELECT u.id FROM User u WHERE u.userId LIKE :keyword OR u.userName LIKE :keyword")
    List<Long> findIdsByUserIdOrUserName(@Param("keyword") String keyword);

    boolean existsByUserId(@Param("userId") String userId);
}
