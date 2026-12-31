package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.security.core.parameters.P;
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

    @Query("SELECT Max(e.code) FROM Employee e WHERE e.code LIKE CONCAT(:yearMonth, '%')")
    Optional<String> findMaxCode(@Param("yearMonth")String yearMonth);

    // 급여(payroll_history) 엑셀 양식 다운로드 시 해당 연월에 등록되지 않은 사원의 데이터를 채워서 다운로드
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

    // 휴가 현황(leave_record) 엑셀 양식 다운로드 (매년 1월 1일 정기 연차 발생)
    @Query("""
        SELECT e FROM Employee e
        WHERE e.deleteYn = 'N'
            AND e.joiningDate <= :oneYearAgo
            AND (e.retirementDate IS NULL OR e.retirementDate >= :baseDate)
            AND NOT EXISTS (
             SELECT 1 FROM LeaveHistory h
             WHERE h.empId = e.id
             AND h.year = :year
             AND h.month = 1
             AND h.reason = '정기 연차 발생'
        )
        ORDER BY e.code
        """)
    List<Employee> findAnnualLeaveEmployees(
            @Param("year") int year,
            @Param("oneYearAgo") LocalDate oneYearAgo,
            @Param("baseDate") LocalDate baseDate);


    // 대시보드
    @Query(value = """
        SELECT COUNT(*)
        FROM employees e
        WHERE e.delete_yn = 'N'
            AND e.joining_date <= CURRENT_DATE
            AND (e.retirement_date IS NULL OR e.retiremnet_date >= CURRENT_DATE)
    """, nativeQuery = true)
    long countActiveEmp();

    @Query(value = """
        SELECT COUNT(*)
        FROM employees e
        WHERE e.delete_yn = 'N'
            AND YEAR(e.joining_date) = YEAR(CURRENT_DATE)
            AND MONTH(e.joining_date) = MONTH(CURRENT_DATE)
            AND e.joining_date <= CURRENT_DATE    
        """, nativeQuery = true)
    long countNewEmp();

    @Query(value = """
        SELECT COUNT(*)
        FROM employees e
        WHERE e.delete_yn = 'N'
            AND YEAR(e.retirement_date) = YEAR(CURRENT_DATE)
            AND MONTH(e.retirement_date) = MONTH(CURRENT_DATE)
            AND e.retirement_date < CURRENT_DATE
        """, nativeQuery = true)
    long countRetirementEmp();

    @Query(value = """
        SELECT COUNT(*)
        FROM employees e
        WHERE e.delete_yn = 'N'
            AND e.joining_date <= :endDate
            AND (e.retirement_date IS NULL
                    OR e.retirement_date >= :startDate)
        """, nativeQuery = true)
    long countPayrollTarget(@Param("startDate") LocalDate startDate,
                            @Param("endDate") LocalDate endDate);
}