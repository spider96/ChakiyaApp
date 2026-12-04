package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.UserReqDto;
import com.school.schoolMngCore.dto.UserRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.entity.UserProfile;
import com.school.schoolMngCore.enums.UserRole;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.mapper.UserMapper;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.repository.UserProfileRepository;
import com.school.schoolMngCore.repository.UserRepository;
import com.school.schoolMngCore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final SchoolRepository schoolRepository;
    private final UserProfileRepository userProfileRepository;

    @Override
    @Transactional
    public UserRespDto createUser(UserReqDto userReqDto, Long schoolId) {
        logger.info("Creating user with username: {} and role: {}", userReqDto.getUsername(), userReqDto.getRole());

        if (userRepository.existsByUsername(userReqDto.getUsername())) {
            throw new BadRequestException("Username already exists");
        }
        if (userRepository.existsByEmailId(userReqDto.getEmailId())) {
            throw new BadRequestException("Email ID already exists");
        }
        if (userRepository.existsByMobileNumber(userReqDto.getMobileNumber())) {
            throw new BadRequestException("Mobile number already exists");
        }

        Optional<School> schoolOpt = Optional.empty();
        if (schoolId != null) {
            schoolOpt = schoolRepository.findBySchoolId(schoolId);
            if (schoolOpt.isEmpty()) {
                throw new ResourceNotFoundException("School not found with ID: " + schoolId);
            }
        }

        School school = schoolOpt.orElse(null);
        validateRole(userReqDto.getRole(), school);

        if (UserRole.ROLE_SYSADMIN.equals(userReqDto.getRole())) {
            List<User> existingSysAdmins = userRepository.findByRole(UserRole.ROLE_SYSADMIN);
            if (!existingSysAdmins.isEmpty()) {
                throw new BadRequestException("SysAdmin already exists. Cannot create another via this endpoint.");
            }
        }

        User user = userMapper.toEntity(userReqDto, school);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setEnabled(userReqDto.isEnabled());

        User savedUser = userRepository.save(user);

        UserProfile savedProfile = null;
        if (school != null) {
            UserProfile profile = new UserProfile();
            profile.setUser(savedUser);
            profile.setSchool(school);
            profile.setName(savedUser.getName());
            profile.setEmail(savedUser.getEmailId());
            profile.setMobileNumber(savedUser.getMobileNumber());
            profile.setSchoolName(school.getSchoolName());
            savedProfile = userProfileRepository.save(profile);
        }

        logger.info("User created successfully with ID: {}", savedUser.getId());
        return enrichWithProfile(userMapper.toResponse(savedUser), savedProfile);
    }

    @Override
    public User getByUsername(String username) {
        logger.info("Fetching user by username: {}", username);
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
    }

    @Override
    @Transactional(readOnly = true)
    public UserRespDto getUserById(Long userId) {
        logger.info("Fetching user by ID: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        return enrichWithProfile(userMapper.toResponse(user), profile);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserRespDto> getUsersBySchoolAndRole(Long schoolId, UserRole role) {
        logger.info("Fetching users for schoolId: {} and role: {}", schoolId, role);
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }
        List<User> users = userRepository.findBySchool_SchoolIdAndRole(schoolId, role);
        return users.stream()
                .map(user -> {
                    UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);
                    return enrichWithProfile(userMapper.toResponse(user), profile);
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public UserRespDto updateUser(Long userId, UserReqDto userReqDto) {
        logger.info("Updating user with ID: {}", userId);
        User existingUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        if (userReqDto.getUsername() != null && !userReqDto.getUsername().equals(existingUser.getUsername())) {
            if (userRepository.existsByUsername(userReqDto.getUsername())) {
                throw new BadRequestException("Username already exists");
            }
            existingUser.setUsername(userReqDto.getUsername());
        }

        if (userReqDto.getPassword() != null && !userReqDto.getPassword().isBlank()) {
            existingUser.setPassword(passwordEncoder.encode(userReqDto.getPassword()));
        }

        if (userReqDto.getRole() != null && !userReqDto.getRole().equals(existingUser.getRole())) {
            throw new BadRequestException("Role cannot be changed after creation");
        }

        User updatedUser = userRepository.save(existingUser);
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        logger.info("User updated successfully with ID: {}", updatedUser.getId());
        return enrichWithProfile(userMapper.toResponse(updatedUser), profile);
    }

    @Override
    @Transactional
    public UserRespDto updateUserStatus(Long userId, boolean enabled) {
        logger.info("Updating user enabled status for ID: {} -> {}", userId, enabled);
        User existingUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        existingUser.setEnabled(enabled);
        User saved = userRepository.save(existingUser);
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        return enrichWithProfile(userMapper.toResponse(saved), profile);
    }

    @Override
    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        logger.info("Resetting password for user ID: {}", userId);
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 6) {
            throw new BadRequestException("Password must be at least 6 characters");
        }
        User existingUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        existingUser.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(existingUser);
    }

    @Override
    @Transactional
    public void deleteUser(Long userId) {
        logger.info("Deleting user with ID: {}", userId);
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with ID: " + userId);
        }
        userProfileRepository.findByUserId(userId).ifPresent(userProfileRepository::delete);
        userRepository.deleteById(userId);
        logger.info("User deleted successfully with ID: {}", userId);
    }

    private UserRespDto enrichWithProfile(UserRespDto dto, UserProfile profile) {
        if (profile != null) {
            dto.setProfileId(profile.getId());
            dto.setImageUrl(profile.getImageUrl());
            dto.setAppointedSubject(profile.getAppointedSubject());
            dto.setTeacherType(profile.getTeacherType());
            dto.setClassCategory(profile.getClassCategory());
            if (profile.getName() != null && !profile.getName().isBlank()) {
                dto.setName(profile.getName());
            }
        }
        return dto;
    }

    private void validateRole(UserRole role, School school) {
        if (role == null) {
            throw new BadRequestException("Role is required");
        }
        if (UserRole.ROLE_SYSADMIN.equals(role) && school != null) {
            throw new BadRequestException("System admin cannot belong to a school");
        }
        if (!UserRole.ROLE_SYSADMIN.equals(role) && school == null) {
            throw new BadRequestException("School is required for non-sysadmin roles");
        }
    }
}
