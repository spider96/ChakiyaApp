package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.SchoolClass;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    Page<SchoolClass> findBySchool_SchoolId(Long schoolId, Pageable pageable);

    List<SchoolClass> findBySchool_SchoolIdAndActiveTrue(Long schoolId);

    boolean existsBySchool_SchoolIdAndClassNameAndSectionAndAcademicYear(
            Long schoolId,
            String className,
            String section,
            String academicYear
    );
}