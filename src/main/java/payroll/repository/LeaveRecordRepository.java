package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.LeaveRecord;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveRecordRepository extends JpaRepository<LeaveRecord, Long>, JpaSpecificationExecutor<LeaveRecord> {

    @Query("SELECT l FROM LeaveRecord l WHERE l.empId = :empId AND l.year = :year AND l.month = :month AND l.deleteYn = 'N'")
    Optional<LeaveRecord> findByEmpIdAndYearAndMonth(@Param("empId") Long empId, @Param("year") int year, @Param("month") int month);

    boolean existsByEmpIdAndYearAndMonthAndDeleteYn(Long empId, int year, int month, String deleteYn);

    @Query("SELECT l FROM LeaveRecord l WHERE l.empId = :empId " +
            "AND (l.year > :startYear OR (l.year = :startYear AND l.month >= :startMonth)) " +
            "AND (l.year < :endYear OR (l.year = :endYear AND l.month <= :endMonth)) " +
            "AND l.deleteYn = 'N'" +
            "ORDER BY l.year DESC, l.month DESC LIMIT 1")
    Optional<LeaveRecord> findRecentLeaveRecord(
            @Param("empId") Long empId,
            @Param("startYear") int startYear,
            @Param("startMonth") int startMonth,
            @Param("endYear") int endYear,
            @Param("endMonth") int endMonth);
}
