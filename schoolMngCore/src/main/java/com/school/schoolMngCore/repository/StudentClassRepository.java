package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.StudentClass;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing student-class enrollments (StudentClass entity).
 * Provides queries for enrollment lookup, validation, history, and bulk operations.
 */
@Repository
public interface StudentClassRepository extends JpaRepository<StudentClass, Long> {

    // ────────────────────────────────────────────────
    //  Basic & Status Lookups
    // ────────────────────────────────────────────────

    Optional<StudentClass> findByIdAndActiveIsTrue(Long id);

    List<StudentClass> findAllByActiveIsTrue();

    long countByActiveIsTrue();

    // ────────────────────────────────────────────────
    //  Student-related queries
    // ────────────────────────────────────────────────

    /**
     * Find the current (active) enrollment of a student
     */
    Optional<StudentClass> findByStudentIdAndActiveIsTrue(Long studentId);

    /**
     * Get full enrollment history of a student, ordered by academic year descending
     */
    List<StudentClass> findByStudentIdOrderBySchoolClassAcademicYearDesc(Long studentId);

    /**
     * Paginated enrollment history of a student
     */
    Page<StudentClass> findByStudentIdOrderBySchoolClassAcademicYearDesc(Long studentId, Pageable pageable);

    /**
     * Check if student has an active enrollment in the given academic year
     */
    boolean existsByStudentIdAndSchoolClassAcademicYearAndActiveIsTrue(
            Long studentId,
            String academicYear
    );

    // ────────────────────────────────────────────────
    //  Class-related queries
    // ────────────────────────────────────────────────

    /**
     * All currently active students in a specific class
     */
    List<StudentClass> findBySchoolClassIdAndActiveIsTrue(Long schoolClassId);

    /**
     * Paginated active students in a class (useful for large classes)
     */
    Page<StudentClass> findBySchoolClassIdAndActiveIsTrue(Long schoolClassId, Pageable pageable);

    /**
     * All enrollments (active + inactive) in a class
     */
    List<StudentClass> findBySchoolClassId(Long schoolClassId);

    Page<StudentClass> findBySchoolClassId(Long schoolClassId, Pageable pageable);

    // ────────────────────────────────────────────────
    //  School-level queries
    // ────────────────────────────────────────────────

    /**
     * All active enrollments in a school
     */
    List<StudentClass> findBySchoolClassSchoolSchoolIdAndActiveIsTrue(Long schoolId);

    Page<StudentClass> findBySchoolClassSchoolSchoolIdAndActiveIsTrue(Long schoolId, Pageable pageable);

    /**
     * All active enrollments in a school for a specific academic year
     */
    List<StudentClass> findBySchoolClassSchoolSchoolIdAndSchoolClassAcademicYearAndActiveIsTrue(
            Long schoolId,
            String academicYear
    );

    Page<StudentClass> findBySchoolClassSchoolSchoolIdAndSchoolClassAcademicYearAndActiveIsTrue(
            Long schoolId,
            String academicYear,
            Pageable pageable
    );

    // ────────────────────────────────────────────────
    //  Roll number & uniqueness checks
    // ────────────────────────────────────────────────

    boolean existsBySchoolClassIdAndRollNumberAndActiveIsTrue(Long schoolClassId, String rollNumber);

    Optional<StudentClass> findBySchoolClassIdAndRollNumberAndActiveIsTrue(Long schoolClassId, String rollNumber);

    // ────────────────────────────────────────────────
    //  Promotion / Bulk operations
    // ────────────────────────────────────────────────

    /**
     * Get all active students in a class ordered by roll number (useful for promotion lists)
     */
    List<StudentClass> findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(Long schoolClassId);

    /**
     * Bulk find by multiple enrollment IDs (useful for batch operations)
     */
    List<StudentClass> findAllByIdInAndActiveIsTrue(Iterable<Long> ids);

    // ────────────────────────────────────────────────
    //  Advanced / Custom queries (using @Query)
    // ────────────────────────────────────────────────

    /**
     * Check if student is enrolled in a specific class (active only)
     */
    @Query("SELECT CASE WHEN COUNT(sc) > 0 THEN true ELSE false END " +
            "FROM StudentClass sc " +
            "WHERE sc.student.id = :studentId " +
            "AND sc.schoolClass.id = :classId " +
            "AND sc.active = true")
    boolean existsActiveEnrollment(@Param("studentId") Long studentId, @Param("classId") Long classId);

    /**
     * Count active students in a class
     */
    @Query("SELECT COUNT(sc) FROM StudentClass sc " +
            "WHERE sc.schoolClass.id = :classId AND sc.active = true")
    long countActiveStudentsInClass(@Param("classId") Long classId);

    /**
     * Count active students in a school
     */
    @Query("SELECT COUNT(sc) FROM StudentClass sc " +
            "WHERE sc.schoolClass.school.schoolId = :schoolId AND sc.active = true")
    long countActiveStudentsInSchool(@Param("schoolId") Long schoolId);

    boolean existsBySchoolClassId(Long schoolClassId);

    List<StudentClass> findAllByStudentIdAndActiveIsTrue(Long studentId);

    void deleteByStudentId(Long studentId);

}