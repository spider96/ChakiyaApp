package com.school.schoolMngCore.dto;

import lombok.*;

import java.time.LocalDate;

/**
 * Public-safe faculty projection returned on the unauthenticated home screen and faculty directory.
 * Strictly excludes PII (Aadhaar, PAN, mobile, email, DOB, addresses, parent names, username).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PublicFacultyDto {

    private Long userId;
    private String name;
    private String schoolName;
    private String appointedSubject;
    private String classCategory;
    private String teacherType;
    private String natureOfAppointment;
    private LocalDate dateOfJoiningService;
    private Integer experienceYears;
    private String photoUrl;
}
