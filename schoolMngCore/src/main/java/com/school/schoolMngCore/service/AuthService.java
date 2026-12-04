package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.LoginReqDto;
import com.school.schoolMngCore.dto.LoginRespDto;

public interface AuthService {

    LoginRespDto login(LoginReqDto loginRequest);
}
