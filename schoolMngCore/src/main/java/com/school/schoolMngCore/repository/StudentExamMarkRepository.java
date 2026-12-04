package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.StudentExamMark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentExamMarkRepository extends JpaRepository<StudentExamMark, Long> {

    List<StudentExamMark> findByExamSubjectId(Long examSubjectId);

    List<StudentExamMark> findByExamSubjectExamClassId(Long examClassId);

    Optional<StudentExamMark> findByExamSubjectIdAndStudentClassId(Long examSubjectId, Long studentClassId);

    long countByExamSubjectId(Long examSubjectId);

    boolean existsByExamSubjectId(Long examSubjectId);

    boolean existsByExamSubjectExamClassId(Long examClassId);

    void deleteByExamSubjectId(Long examSubjectId);
}
