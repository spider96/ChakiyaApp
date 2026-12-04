package com.school.schoolMngCore.dto;


import lombok.*;

@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
public class SchoolRespDto {

    private Long schoolId;
    private String schoolName;
    private String code;
    private String affiliation;
    private String address;
    private String contactEmail;
    private String contactPhone;
}
