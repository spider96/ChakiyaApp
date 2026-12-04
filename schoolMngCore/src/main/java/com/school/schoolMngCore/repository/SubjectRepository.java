package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findBySchoolSchoolIdOrderByNameAsc(Long schoolId);

    List<Subject> findBySchoolSchoolIdAndActiveTrueOrderByNameAsc(Long schoolId);

    Optional<Subject> findByIdAndSchoolSchoolId(Long id, Long schoolId);

    boolean existsBySchoolSchoolIdAndNameIgnoreCase(Long schoolId, String name);

    boolean existsBySchoolSchoolIdAndNameIgnoreCaseAndIdNot(Long schoolId, String name, Long id);
}
