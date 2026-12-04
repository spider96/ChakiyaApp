package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    List<User> findBySchool_SchoolIdAndRole(Long schoolId, UserRole role);

    List<User> findBySchool_SchoolIdAndRoleAndEnabledTrueOrderByNameAsc(Long schoolId, UserRole role);

    List<User> findByRole(UserRole role);

    boolean existsByUsername(String username);

    boolean existsByEmailId(String emailId);

    boolean existsByMobileNumber(String mobileNumber);
}