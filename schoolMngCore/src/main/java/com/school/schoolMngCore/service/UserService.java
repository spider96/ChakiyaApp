package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.UserReqDto;
import com.school.schoolMngCore.dto.UserRespDto;
import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.enums.UserRole;

import java.util.List;

public interface UserService {

    UserRespDto createUser(UserReqDto userReqDto, Long schoolId);

    User getByUsername(String username);

    UserRespDto getUserById(Long userId);

    List<UserRespDto> getUsersBySchoolAndRole(Long schoolId, UserRole role);

    UserRespDto updateUser(Long userId, UserReqDto userReqDto);

    UserRespDto updateUserStatus(Long userId, boolean enabled);

    void resetPassword(Long userId, String newPassword);

    void deleteUser(Long userId);
}
