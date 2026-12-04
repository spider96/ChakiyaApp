package com.school.schoolMngCore.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LoginRespDto {
    private String name;
    private Long schoolId;
    private String userId;
    private String token;
    private String role;
}
