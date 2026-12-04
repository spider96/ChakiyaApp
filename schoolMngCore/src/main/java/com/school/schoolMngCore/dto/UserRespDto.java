package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRespDto {

    private Long id;

    private Long schoolId;

    private String name;

    private String username;

    private String emailId;

    private String mobileNumber;

    private UserRole role;

    private boolean enabled;

    private Long profileId;
    private String imageUrl;
    private String appointedSubject;
    private String teacherType;
    private String classCategory;
}
