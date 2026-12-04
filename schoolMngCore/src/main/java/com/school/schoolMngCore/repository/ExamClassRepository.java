package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.ExamClass;
import com.school.schoolMngCore.enums.ExamClassStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamClassRepository extends JpaRepository<ExamClass, Long> {

    List<ExamClass> findByExamIdOrderBySchoolClassClassNameAscSchoolClassSectionAsc(Long examId);

    Optional<ExamClass> findByIdAndExamSchoolSchoolId(Long id, Long schoolId);

    Optional<ExamClass> findByExamIdAndSchoolClassId(Long examId, Long schoolClassId);

    boolean existsByExamIdAndSchoolClassId(Long examId, Long schoolClassId);

    List<ExamClass> findByExamIdAndStatus(Long examId, ExamClassStatus status);

    List<ExamClass> findByExamSchoolSchoolIdAndStatusOrderByExamPublishedAtDesc(Long schoolId, ExamClassStatus status);
}
