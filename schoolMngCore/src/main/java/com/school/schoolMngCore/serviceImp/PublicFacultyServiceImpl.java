package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.PublicFacultyDto;
import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.entity.UserProfile;
import com.school.schoolMngCore.enums.UserRole;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.repository.UserProfileRepository;
import com.school.schoolMngCore.repository.UserRepository;
import com.school.schoolMngCore.service.PublicFacultyService;
import com.school.schoolMngCore.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.Period;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PublicFacultyServiceImpl implements PublicFacultyService {

    private final SchoolRepository schoolRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final StorageService storageService;

    @Override
    @Transactional(readOnly = true)
    public List<PublicFacultyDto> getPublicFacultyBySchool(Long schoolId, String serverBaseUrl) {
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }

        List<User> activeTeachers = userRepository
                .findBySchool_SchoolIdAndRoleAndEnabledTrueOrderByNameAsc(schoolId, UserRole.ROLE_TEACHER);

        Map<Long, UserProfile> profilesByUserId = userProfileRepository
                .findBySchool_SchoolIdAndUser_RoleAndUser_EnabledTrue(schoolId, UserRole.ROLE_TEACHER)
                .stream()
                .filter(profile -> profile.getUser() != null && profile.getUser().getId() != null)
                .collect(Collectors.toMap(
                        profile -> profile.getUser().getId(),
                        Function.identity(),
                        (first, second) -> first
                ));

        return activeTeachers.stream()
                .map(user -> toPublicDto(user, profilesByUserId.get(user.getId()), serverBaseUrl))
                .sorted(Comparator.comparing(
                        dto -> dto.getName() != null ? dto.getName().toLowerCase() : ""
                ))
                .toList();
    }

    private PublicFacultyDto toPublicDto(User user, UserProfile profile, String serverBaseUrl) {
        String displayName = (profile != null && StringUtils.hasText(profile.getName()))
                ? profile.getName().trim()
                : user.getName();

        String schoolName = null;
        if (profile != null && StringUtils.hasText(profile.getSchoolName())) {
            schoolName = profile.getSchoolName().trim();
        } else if (user.getSchool() != null) {
            schoolName = user.getSchool().getSchoolName();
        }

        LocalDate joiningDate = profile != null ? profile.getDateOfJoiningService() : null;
        Integer experienceYears = calculateExperienceYears(joiningDate);
        String photoUrl = profile != null ? buildSignedPhotoUrl(profile.getImageUrl(), serverBaseUrl) : null;

        return PublicFacultyDto.builder()
                .userId(user.getId())
                .name(displayName)
                .schoolName(schoolName)
                .appointedSubject(profile != null ? profile.getAppointedSubject() : null)
                .classCategory(profile != null ? profile.getClassCategory() : null)
                .teacherType(profile != null ? profile.getTeacherType() : null)
                .natureOfAppointment(profile != null ? profile.getNatureOfAppointment() : null)
                .dateOfJoiningService(joiningDate)
                .experienceYears(experienceYears)
                .photoUrl(photoUrl)
                .build();
    }

    private Integer calculateExperienceYears(LocalDate dateOfJoiningService) {
        if (dateOfJoiningService == null || dateOfJoiningService.isAfter(LocalDate.now())) {
            return null;
        }
        return Period.between(dateOfJoiningService, LocalDate.now()).getYears();
    }

    private String buildSignedPhotoUrl(String rawImageUrl, String serverBaseUrl) {
        if (!StringUtils.hasText(rawImageUrl)) {
            return null;
        }
        String trimmed = rawImageUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }

        Map<String, String> params = storageService.generateSignedParams(trimmed);
        String prefix = StringUtils.hasText(serverBaseUrl) ? serverBaseUrl : "";
        return prefix + "/api/upload/view?" +
                "file=" + params.get("file") +
                "&exp=" + params.get("exp") +
                "&sig=" + params.get("sig");
    }
}
