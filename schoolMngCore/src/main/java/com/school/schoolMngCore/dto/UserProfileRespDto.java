package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.constants.Gender;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileRespDto {

    private Long id;
    private Long userId;
    private Long schoolId;

    private String name;
    private Gender gender;
    private LocalDate dateOfBirth;
    private String mobileNumber;
    private String email;
    private String imageUrl;

    private String teacherType;
    private String appointedSubject;
    private String postingDistrict;
    private String postingBlock;
}
