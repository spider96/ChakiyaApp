package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.Attendance;
import com.school.schoolMngCore.enums.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    boolean existsByStudentClassIdAndAttendanceDate(
            Long studentClassId,
            LocalDate attendanceDate
    );

    Optional<Attendance> findByStudentClassIdAndAttendanceDate(
            Long studentClassId,
            LocalDate attendanceDate
    );

    List<Attendance> findByStudentClassSchoolClassIdAndAttendanceDate(
            Long classId,
            LocalDate date
    );

    List<Attendance> findByStudentClassStudentId(Long studentId);

    List<Attendance> findByStudentClassStudentIdAndAttendanceDateBetween(
            Long studentId,
            LocalDate startDate,
            LocalDate endDate
    );

    // ─── Summaries ────────────────────────────────────

    /**
     * Student summary by status in date range
     */
    @Query("SELECT a.status, COUNT(a) FROM Attendance a " +
            "WHERE a.studentClass.student.id = :studentId " +
            "AND a.attendanceDate BETWEEN :startDate AND :endDate " +
            "GROUP BY a.status")
    List<Object[]> getAttendanceSummaryByStudentAndDateRange(
            @Param("studentId") Long studentId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /**
     * Class summary by status in date range
     */
    @Query("SELECT a.status, COUNT(a) FROM Attendance a " +
            "WHERE a.studentClass.schoolClass.id = :classId " +
            "AND a.attendanceDate BETWEEN :startDate AND :endDate " +
            "GROUP BY a.status")
    List<Object[]> getClassAttendanceSummaryByDateRange(
            @Param("classId") Long classId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /**
     * School summary by status in date range
     */
    @Query("SELECT a.status, COUNT(a) FROM Attendance a " +
            "WHERE a.studentClass.schoolClass.school.schoolId = :schoolId " +
            "AND a.attendanceDate BETWEEN :startDate AND :endDate " +
            "GROUP BY a.status")
    List<Object[]> getSchoolAttendanceSummaryByDateRange(
            @Param("schoolId") Long schoolId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT a.studentClass.schoolClass.id, a.status, COUNT(a) FROM Attendance a " +
            "WHERE a.studentClass.schoolClass.school.schoolId = :schoolId " +
            "AND a.attendanceDate BETWEEN :startDate AND :endDate " +
            "GROUP BY a.studentClass.schoolClass.id, a.status")
    List<Object[]> getClassWiseAttendanceSummaryBySchoolAndDateRange(
            @Param("schoolId") Long schoolId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT a.studentClass.student.id, a.status, COUNT(a) FROM Attendance a " +
            "WHERE a.studentClass.schoolClass.id = :classId " +
            "AND a.attendanceDate BETWEEN :startDate AND :endDate " +
            "GROUP BY a.studentClass.student.id, a.status")
    List<Object[]> getStudentWiseAttendanceSummaryByClassAndDateRange(
            @Param("classId") Long classId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Modifying
    @Query("DELETE FROM Attendance a WHERE a.studentClass.student.id = :studentId")
    void deleteByStudentClassStudentId(@Param("studentId") Long studentId);
}