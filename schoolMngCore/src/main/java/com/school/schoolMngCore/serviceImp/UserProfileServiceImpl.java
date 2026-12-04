package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.UserProfileReqDto;
import com.school.schoolMngCore.dto.UserProfileRespDetailsDto;
import com.school.schoolMngCore.dto.UserProfileRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.entity.UserProfile;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ConflictException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.mapper.UserProfileMapper;
import com.school.schoolMngCore.repository.UserProfileRepository;
import com.school.schoolMngCore.repository.UserRepository;
import com.school.schoolMngCore.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileServiceImpl.class);

    private final UserProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final UserProfileMapper profileMapper;

    @Override
    @Transactional
    public UserProfileRespDto createProfile(UserProfileReqDto dto) {
        log.info("Creating profile for userId: {}", dto.getUserId());

        validateUserId(dto.getUserId());

        if (profileRepository.existsByUserId(dto.getUserId())) {
            throw new ConflictException("Profile already exists for this user");
        }

        User user = getUserOrThrow(dto.getUserId());
        School school = user.getSchool();
        if (school == null) {
            throw new BadRequestException("User is not assigned to a school");
        }

        UserProfile profile = profileMapper.toEntity(dto, user, school);
        UserProfile saved = profileRepository.save(profile);

        log.info("Profile created -> profileId: {}, userId: {}", saved.getId(), saved.getUser().getId());
        return profileMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserProfileRespDto createOrUpdateProfile(UserProfileReqDto dto) {
        log.info("createOrUpdateProfile for userId: {}", dto.getUserId());
        validateUserId(dto.getUserId());
        UserProfile saved = upsertProfileEntity(getUserOrThrow(dto.getUserId()), dto);
        return profileMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserProfileRespDetailsDto upsertProfileByUserId(Long userId, UserProfileReqDto dto) {
        log.info("upsertProfileByUserId -> userId: {}", userId);
        validateUserId(userId);
        if (dto.getUserId() != null && !dto.getUserId().equals(userId)) {
            throw new BadRequestException("User ID mismatch");
        }
        User user = getUserOrThrow(userId);
        UserProfile saved = upsertProfileEntity(user, dto);
        return profileMapper.toResponseDtls(saved);
    }

    @Override
    @Transactional
    public UserProfileRespDetailsDto getProfileByUserId(Long userId) {
        log.info("getProfileByUserId -> userId: {}", userId);
        User user = getUserOrThrow(userId);
        return buildOrFetchDetailsDto(user);
    }

    @Override
    @Transactional
    public UserProfileRespDetailsDto getProfileByUsernameForAdmin(String username) {
        log.info("getProfileByUsernameForAdmin -> username: {}", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return buildOrFetchDetailsDto(user);
    }

    @Override
    @Transactional
    public UserProfileRespDetailsDto getProfileByUsername(String username) {
        log.info("getProfileByUsername -> username: {}", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return buildOrFetchDetailsDto(user);
    }

    @Override
    @Transactional
    public UserProfileRespDto updateProfile(Long profileId, UserProfileReqDto dto) {
        log.info("updateProfile -> profileId: {}", profileId);

        UserProfile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found with ID: " + profileId));

        profileMapper.updateEntityFromDto(dto, profile);
        syncUserFields(profile.getUser(), dto);
        UserProfile saved = profileRepository.save(profile);

        return profileMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserProfileRespDetailsDto updateOwnAvatar(String username, String imageUrl) {
        log.info("updateOwnAvatar -> username: {}", username);
        if (!StringUtils.hasText(imageUrl)) {
            throw new BadRequestException("Image URL is required");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        UserProfile profile = getOrProvisionProfile(user);
        if (profile == null) {
            throw new BadRequestException("Profile record cannot be created without an assigned school");
        }

        profile.setImageUrl(imageUrl.trim());
        UserProfile saved = profileRepository.save(profile);
        return profileMapper.toResponseDtls(saved);
    }

    @Override
    @Transactional
    public void deleteProfile(Long profileId) {
        log.warn("deleteProfile -> profileId: {}", profileId);

        if (!profileRepository.existsById(profileId)) {
            throw new ResourceNotFoundException("Profile not found with ID: " + profileId);
        }

        profileRepository.deleteById(profileId);
    }

    // ────────────────────────────────────────────────
    //  Helpers
    // ────────────────────────────────────────────────

    private UserProfile upsertProfileEntity(User user, UserProfileReqDto dto) {
        School school = user.getSchool();
        if (school == null) {
            throw new BadRequestException("User is not assigned to a school");
        }

        UserProfile profile = profileRepository.findByUserId(user.getId())
                .map(existing -> {
                    profileMapper.updateEntityFromDto(dto, existing);
                    return existing;
                })
                .orElseGet(() -> profileMapper.toEntity(dto, user, school));

        if (!StringUtils.hasText(profile.getName())) {
            profile.setName(user.getName());
        }
        if (!StringUtils.hasText(profile.getEmail())) {
            profile.setEmail(user.getEmailId());
        }
        if (!StringUtils.hasText(profile.getMobileNumber())) {
            profile.setMobileNumber(user.getMobileNumber());
        }
        if (!StringUtils.hasText(profile.getSchoolName())) {
            profile.setSchoolName(school.getSchoolName());
        }

        syncUserFields(user, dto);
        return profileRepository.save(profile);
    }

    private UserProfile getOrProvisionProfile(User user) {
        return profileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    if (user.getSchool() == null) {
                        return null;
                    }
                    UserProfile profile = new UserProfile();
                    profile.setUser(user);
                    profile.setSchool(user.getSchool());
                    profile.setName(user.getName());
                    profile.setEmail(user.getEmailId());
                    profile.setMobileNumber(user.getMobileNumber());
                    profile.setSchoolName(user.getSchool().getSchoolName());
                    return profileRepository.save(profile);
                });
    }

    private UserProfileRespDetailsDto buildOrFetchDetailsDto(User user) {
        UserProfile profile = getOrProvisionProfile(user);
        if (profile != null) {
            return profileMapper.toResponseDtls(profile);
        }

        UserProfileRespDetailsDto fallback = new UserProfileRespDetailsDto();
        fallback.setUserId(user.getId());
        fallback.setUsername(user.getUsername());
        fallback.setRole(user.getRole() != null ? user.getRole().name() : null);
        fallback.setEnabled(user.isEnabled());
        fallback.setName(user.getName());
        fallback.setEmail(user.getEmailId());
        fallback.setMobileNumber(user.getMobileNumber());
        return fallback;
    }

    private void syncUserFields(User user, UserProfileReqDto dto) {
        if (user == null || dto == null) {
            return;
        }
        boolean changed = false;
        if (StringUtils.hasText(dto.getName()) && !dto.getName().equals(user.getName())) {
            user.setName(dto.getName().trim());
            changed = true;
        }
        if (changed) {
            userRepository.save(user);
        }
    }

    private void validateUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BadRequestException("Valid user ID is required");
        }
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
    }
}
