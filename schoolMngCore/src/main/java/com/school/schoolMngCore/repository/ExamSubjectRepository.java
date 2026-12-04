package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.ExamSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamSubjectRepository extends JpaRepository<ExamSubject, Long> {

    List<ExamSubject> findByExamClassIdOrderByExamDateAscIdAsc(Long examClassId);

    Optional<ExamSubject> findByIdAndExamClassExamSchoolSchoolId(Long id, Long schoolId);

    boolean existsByExamClassIdAndSubjectId(Long examClassId, Long subjectId);

    boolean existsByExamClassExamId(Long examId);

    long countByExamClassId(Long examClassId);

    List<ExamSubject> findByExamClassExamSchoolSchoolIdAndExamDateIsNotNullOrderByExamDateAscStartTimeAsc(Long schoolId);

    boolean existsBySubjectId(Long subjectId);
}
