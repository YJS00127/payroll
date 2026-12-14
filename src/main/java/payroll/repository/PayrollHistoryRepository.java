package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.PayrollHistory;

import java.util.List;
import java.util.Optional;

public interface PayrollHistoryRepository extends JpaRepository<PayrollHistory, Long>, JpaSpecificationExecutor<PayrollHistory> {
    boolean existsByEmpIdAndYearAndMonth(@Param("empId") Long empId, @Param("year") int year, @Param("month") int month);

    @Query(value = "SELECT SUM(gross_salary) FROM payroll_history WHERE emp_id = :empId AND year = :year AND delete_yn = 'N'", nativeQuery = true)
    Optional<Integer> sumYearGrossSalary(@Param("empId") Long empId, @Param("year") int year);

    @Query(value = "SELECT SUM(health_insurance) FROM payroll_history WHERE emp_id = :empId AND year = :year", nativeQuery = true)
    Optional<Integer> sumYearHealthInsurance(@Param("empId")Long empId, @Param("year")int year);

    @Query("SELECT p FROM PayrollHistory p WHERE p.id IN :ids AND p.deleteYn = 'N'")
    List<PayrollHistory> findByIds(@Param("ids") List<Long> ids);

    @Query("SELECT p FROM PayrollHistory p WHERE p.empId = :empId AND p.year = :year AND p.month <= :month AND p.deleteYn = 'N'")
    List<PayrollHistory> findPayrollForAdjustment(@Param("empId") Long empId, @Param("year") int year, @Param("month") int month);

    @Query("SELECT p FROM PayrollHistory p WHERE p.id IN :ids AND p.deleteYn = 'N' ORDER BY p.year ASC, p.month ASC, p.empId ASC")
    List<PayrollHistory> findByIdsOrderByDate(@Param("ids") List<Long> ids);
}
