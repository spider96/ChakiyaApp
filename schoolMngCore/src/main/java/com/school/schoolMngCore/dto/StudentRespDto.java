package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.constants.Gender;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentRespDto {

    private Long id;

    private Long schoolId;
    private String schoolName;

    private boolean aadhar;
    private String aadharNumber;

    private String name;
    private LocalDate dateOfBirth;

    private String fatherName;
    private String motherName;
    private Gender gender;

    private String socialCategory;
    private String religion;

    private String studentAddress;
    private String district;
    private String block;

    private String mobileNumber;
    private String email;
    private String image;

    private Long schoolClassId;
    private Long studentClassId;
    private String className;
    private String section;
    private String academicYear;

    private String rollNumber;

    private String admissionNumber;
    private LocalDate dateOfAdmission;

    /* ===== Banking Details ===== */

    private String accountNo;
    private String accountHolderName;
    private String studentBankName;
    private String ifsc;

    private boolean active;
    private LocalDateTime deletedAt;
    private String deletedBy;

    /* ===== Audit ===== */
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
