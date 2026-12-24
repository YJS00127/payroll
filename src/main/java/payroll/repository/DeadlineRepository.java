package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import payroll.entity.Deadline;

import java.util.List;

public interface DeadlineRepository extends JpaRepository<Deadline, Long> {
    @Query("SELECT d FROM Deadline d WHERE d.year = :year")
    List<Deadline> findAllByYear(int year);
}
