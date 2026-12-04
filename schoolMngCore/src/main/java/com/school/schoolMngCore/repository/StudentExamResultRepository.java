package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.StudentExamResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentExamResultRepository extends JpaRepository<StudentExamResult, Long> {

    List<StudentExamResult> findByExamClassIdOrderByRankInClassAscStudentClassRollNumberAsc(Long examClassId);

    Optional<StudentExamResult> findByExamClassIdAndStudentClassId(Long examClassId, Long studentClassId);

    @Query("""
        SELECT r FROM StudentExamResult r
        JOIN FETCH r.examClass ec
        JOIN FETCH ec.exam e
        JOIN FETCH ec.schoolClass sc
        JOIN FETCH r.studentClass stc
        JOIN FETCH stc.student st
        WHERE e.id = :examId
          AND e.school.schoolId = :schoolId
          AND ec.status = com.school.schoolMngCore.enums.ExamClassStatus.PUBLISHED
          AND LOWER(TRIM(st.admissionNumber)) = LOWER(:admissionNumber)
          AND st.dateOfBirth = :dateOfBirth
    """)
    Optional<StudentExamResult> findPublishedResultByExamAndAdmissionNumberAndDob(
            @Param("schoolId") Long schoolId,
            @Param("examId") Long examId,
            @Param("admissionNumber") String admissionNumber,
            @Param("dateOfBirth") LocalDate dateOfBirth
    );

    void deleteByExamClassId(Long examClassId);
}
