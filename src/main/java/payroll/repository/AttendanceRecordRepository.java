package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import payroll.entity.AttendanceRecord;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;


public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long>, JpaSpecificationExecutor<AttendanceRecord> {
    boolean existsByEmpIdAndWorkDate(@Param("empId") Long empId, @Param("workDate") LocalDate workDate);

    Optional<AttendanceRecord> findByEmpIdAndWorkDate(
            @Param("empId") Long empId, @Param("workDate") LocalDate workDate);

    @Query("SELECT a FROM AttendanceRecord a WHERE a.empId = :empId AND a.workDate >= :start AND a.workDate <= :end")
    List<AttendanceRecord> findByEmpIdPeriod(@Param("empId") Long empId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query(value = """
    SELECT EXISTS(
        SELECT 1 FROM attendance_record a
        WHERE a.emp_id = :empId AND
            a.work_date >= :startDate AND
            a.work_date <= :endDate AND
            a.status NOT IN ('휴가', '반차', '반반차'))
    """, nativeQuery = true)
    Integer existsWorkedAttendance(@Param("empId") Long empId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);


    // 대시보드
    @Query(value = """
        SELECT COUNT(*)
        FROM attendance_record a
        WHERE a.work_date = CURRENT_DATE
    """, nativeQuery = true)
    long countAttendance();

    @Query(value = """
        SELECT COUNT(*)
        FROM attendance_record a
        WHERE a.work_date = CURRENT_DATE
            AND a.status = "지각"
        """, nativeQuery = true)
    long countLate();

    @Query(value = """
        SELECT COUNT(*)
        FROM attendance_record a
        WHERE a.work_date = CURRENT_DATE
            AND a.status = "결근"
        """, nativeQuery = true)
    long countAbsent();

    @Query(value = """
        SELECT COUNT(*)
        FROM attendance_record a
        WHERE a.work_date = CURRENT_DATE
            AND a.status IN ('휴가', '반차', '반반차')
        """, nativeQuery = true)
    long countLeave();
}