package com.school.schoolMngCore.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchoolClassRespDto {

    private Long id;

    private Long schoolId;
    private String schoolName;
    private String className;
    private String section;
    private String academicYear;

    private boolean active;
}
