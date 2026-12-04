package com.school.schoolMngCore.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.school.schoolMngCore.entity.Exam;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findBySchool_SchoolId(Long schoolId);
}
