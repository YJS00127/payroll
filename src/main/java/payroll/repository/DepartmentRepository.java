package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.Department;

import java.util.*;

public interface DepartmentRepository extends JpaRepository<Department, Long>, JpaSpecificationExecutor<Department> {
    @Query("SELECT d.name FROM Department d WHERE d.id = :id")
    String findNameById(@Param("id") Long id);

    boolean existsByCode(@Param("code") String code);

    @Query("SELECT d.id FROM Department d WHERE d.code = :code")
    Optional<Long> findIdByCode(@Param("code")String code);

    @Query("SELECT d.id FROM Department d WHERE d.code = :code AND d.deleteYn = 'N'")
    Optional<Long> findIdByCodeAndDeleteYn(@Param("code")String code);

    @Query("SELECT d.id FROM Department d WHERE d.code LIKE :keyword OR d.name LIKE :keyword")
    List<Long> findIdsByCodeOrName(@Param("keyword") String keyword);


    // 대시보드
    @Query(value = """
        SELECT COUNT(*)
        FROM departments d
        WHERE d.delete_yn = 'N'
        """, nativeQuery = true)
    long countDept();
}
