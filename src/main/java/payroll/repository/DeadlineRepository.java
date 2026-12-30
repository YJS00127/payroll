package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.Deadline;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DeadlineRepository extends JpaRepository<Deadline, Long>, JpaSpecificationExecutor<Deadline>{
    @Query("SELECT d FROM Deadline d WHERE d.year = :year ORDER BY d.createdAt DESC, d.id DESC")
    List<Deadline> findAllByYear(int year);

    @Query(value = """
        SELECT * FROM deadline_history
            WHERE year = :year AND month = :month
            ORDER BY created_at DESC, id DESC LIMIT 1
        """, nativeQuery = true)
    Optional<Deadline> findFirstDeadlineByYearMonth(@Param("year")int year, @Param("month")int month);

    @Query(value = """
        SELECT after_deadline FROM deadline_history
            WHERE year = :year AND month = :month
            ORDER BY created_at DESC, id DESC LIMIT 1
        """, nativeQuery = true)
    Optional<LocalDate> findRecentAfterDeadlineByYearMonth(@Param("year")int year, @Param("month")int month);


}
