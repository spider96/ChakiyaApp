package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.Exam;
import com.school.schoolMngCore.enums.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findBySchool_SchoolId(Long schoolId);

    List<Exam> findBySchoolSchoolIdOrderByCreatedAtDescIdDesc(Long schoolId);

    List<Exam> findBySchoolSchoolIdAndStatusOrderByCreatedAtDescIdDesc(Long schoolId, ExamStatus status);

    Optional<Exam> findByIdAndSchoolSchoolId(Long id, Long schoolId);
}
