package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.Employee;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {
    Optional<Employee> findByCode(@Param("code") String code);

    @Query("SELECT e FROM Employee e WHERE e.id = :id AND e.deleteYn = 'N'")
    Optional<Employee> findByIdAndDeleteYn(@Param("id") Long id);

    @Query("SELECT e.code FROM Employee e WHERE e.id = :id")
    Optional<String> findCodeById(@Param("id") Long id);

    @Query("SELECT e FROM Employee e WHERE e.code = :code AND e.deleteYn = 'N'")
    Optional<Employee> findByCodeAndDeleteYn(@Param("code") String code);

    boolean existsByCode(@Param("code") String code);

    boolean existsByDeptIdAndDeleteYn(@Param("deptId")Long deptId, @Param("deleteYn")String deleteYn);

    boolean existsByDeptIdInAndDeleteYn(@Param("deptId")List<Long> deptIds, @Param("deleteYn")String deleteYn);

    @Query("SELECT e.id FROM Employee e WHERE e.name LIKE :keyword OR e.code LIKE :keyword")
    List<Long> findIdsByNameOrCode(@Param("keyword") String keyword);

    @Query("SELECT e.id FROM Employee e WHERE e.rank = :rank")
    List<Long> findIdsByRank(@Param("rank") String rank);

    @Query("SELECT e.id FROM Employee e WHERE e.deptId = :deptId")
    List<Long> findIdsByDeptId(@Param("deptId") Long deptId);

    @Query("SELECT e.hourlyWage FROM Employee e WHERE e.id = :id")
    Optional<Integer> findHourlyWageById(@Param("id") Long id);

    @Query("SELECT Max(e.code) FROM Employee e WHERE e.code LIKE CONCAT(:yearMonth, '%')")
    Optional<String> findMaxCode(@Param("yearMonth")String yearMonth);

    @Query("""
        SELECT e FROM Employee e
        WHERE e.deleteYn = 'N'
            AND e.joiningDate <= :endDate
            AND (e.retirementDate IS NULL OR e.retirementDate >= :startDate)
            AND NOT EXISTS(
                SELECT p.id FROM PayrollHistory p
                WHERE p.empId = e.id
                    AND p.year = :year
                    AND p.month = :month
                    AND p.deleteYn = 'N'
            )
        ORDER BY e.code
     """)
    List<Employee> findNotInsertPayrollEmployees(@Param("year") int year, @Param("month") int month,
                                                @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}

