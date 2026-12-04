package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.UserProfileReqDto;
import com.school.schoolMngCore.dto.UserProfileRespDetailsDto;
import com.school.schoolMngCore.dto.UserProfileRespDto;

public interface UserProfileService {

    UserProfileRespDto createProfile(UserProfileReqDto dto);

    UserProfileRespDto createOrUpdateProfile(UserProfileReqDto dto);

    UserProfileRespDetailsDto upsertProfileByUserId(Long userId, UserProfileReqDto dto);

    UserProfileRespDetailsDto getProfileByUserId(Long userId);

    UserProfileRespDetailsDto getProfileByUsernameForAdmin(String username);

    UserProfileRespDetailsDto getProfileByUsername(String username);

    UserProfileRespDto updateProfile(Long profileId, UserProfileReqDto dto);

    UserProfileRespDetailsDto updateOwnAvatar(String username, String imageUrl);

    void deleteProfile(Long profileId);
}
