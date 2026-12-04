package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.School;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SchoolRepository extends JpaRepository<School, Long> {

    Optional<School> findByCode(String code);

    Optional<School> findBySchoolId(Long schoolId);

    boolean existsBySchoolId(Long schoolId);

    boolean existsByCode(String code);
}
