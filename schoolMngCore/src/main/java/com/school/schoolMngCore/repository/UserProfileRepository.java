package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.UserProfile;
import com.school.schoolMngCore.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    Optional<UserProfile> findByUserId(Long userId);

    Optional<UserProfile> findByUser_Username(String username);  // more efficient join

    List<UserProfile> findBySchool_SchoolIdAndUser_RoleAndUser_EnabledTrue(Long schoolId, UserRole role);

    boolean existsByUserId(Long userId);

    boolean existsByUser_Username(String username);
}