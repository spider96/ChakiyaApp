package com.school.schoolMngCore.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentClassRespDto {

    private Long id;

    private Long studentId;
    private String studentName;

    private Long schoolClassId;
    private String className;
    private String section;
    private String academicYear;

    private String rollNumber;
    private Long schoolId;
    private boolean active;
}
