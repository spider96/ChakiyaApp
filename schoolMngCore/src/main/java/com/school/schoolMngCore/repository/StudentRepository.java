package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Student entity operations.
 * Handles student lookups, uniqueness checks, and current class details.
 */
@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    // ────────────────────────────────────────────────
    //  Basic & Existence Checks
    // ────────────────────────────────────────────────

    Optional<Student> findByIdAndActiveIsTrue(Long id);

    boolean existsByAadharNumber(String aadharNumber);

    boolean existsByAdmissionNumberAndSchoolSchoolId(String admissionNumber, Long schoolId);

    // ────────────────────────────────────────────────
    //  School-related Queries
    // ────────────────────────────────────────────────

    List<Student> findBySchoolSchoolId(Long schoolId);

    List<Student> findBySchoolSchoolIdAndActive(Long schoolId, boolean active);

    List<Student> findBySchoolSchoolIdAndActiveIsTrue(Long schoolId);

    long countBySchoolSchoolIdAndActiveIsTrue(Long schoolId);

    // ────────────────────────────────────────────────
    //  Search / Filter
    // ────────────────────────────────────────────────

    List<Student> findByNameContainingIgnoreCaseAndSchoolSchoolId(
            String name, Long schoolId);

    // ────────────────────────────────────────────────
    //  Current Class Details (Single Row per Student)
    // ────────────────────────────────────────────────

    /**
     * Returns students with their CURRENT active class details (if any).
     * Uses LEFT JOIN to include students without class.
     * Ensures only one row per student by selecting the active enrollment.
     */
    @Query("""
        SELECT s, 
               sc.rollNumber, 
               cl.className, 
               cl.section, 
               cl.academicYear 
        FROM Student s 
        LEFT JOIN StudentClass sc 
            ON sc.student = s AND sc.active = true 
        LEFT JOIN sc.schoolClass cl
        WHERE s.school.schoolId = :schoolId
        ORDER BY s.name ASC
    """)
    List<Object[]> findStudentsWithCurrentClassDetailsBySchoolId(@Param("schoolId") Long schoolId);

    /**
     * Same as above but for a specific student
     */
    @Query("""
        SELECT s, 
               sc.rollNumber, 
               cl.className, 
               cl.section, 
               cl.academicYear 
        FROM Student s 
        LEFT JOIN StudentClass sc 
            ON sc.student = s AND sc.active = true 
        LEFT JOIN sc.schoolClass cl
        WHERE s.id = :studentId
    """)
    List<Object[]> findStudentWithCurrentClassDetailsById(@Param("studentId") Long studentId);

    // ────────────────────────────────────────────────
    //  Legacy / Alternative method (if you still need it)
    //  But prefer the new ones above for correctness
    // ────────────────────────────────────────────────

    /**
     * @deprecated Use findStudentsWithCurrentClassDetailsBySchoolId instead
     * This version may return multiple rows per student if they have history
     */
    @Deprecated
    @Query("SELECT s, sc.rollNumber, cl.className, cl.section, cl.academicYear " +
            "FROM Student s " +
            "LEFT JOIN StudentClass sc ON sc.student = s " +
            "LEFT JOIN sc.schoolClass cl")
    List<Object[]> findAllStudentsWithClassDetails();
}