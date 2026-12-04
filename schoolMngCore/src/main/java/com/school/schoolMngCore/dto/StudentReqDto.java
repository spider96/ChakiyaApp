package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.constants.Gender;
import com.school.schoolMngCore.entity.School;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentReqDto {

    @NotBlank(message = "Student name is required")
    private String name;

    @NotNull(message = "School ID is required")
    private Long schoolId;

    private boolean aadhar;

    @Pattern(
            regexp = "^\\d{12}$",
            message = "Aadhar number must be 12 digits"
    )
    private String aadharNumber;

    private LocalDate dateOfBirth;

    private String fatherName;
    private String motherName;

    private Gender gender;

    private String socialCategory;
    private String religion;

    private String studentAddress;

    private String rollNumber;

    private Long schoolClassId;

    private String district;
    private String block;

    @Pattern(
            regexp = "^[0-9]{10}$",
            message = "Mobile number must be 10 digits"
    )
    private String mobileNumber;

    @Email(message = "Email should be valid")
    private String email;

    private String image;

    @NotBlank(message = "Admission number is required")
    private String admissionNumber;

    @NotNull(message = "Date of admission is required")
    private LocalDate dateOfAdmission;

    /* ===== Banking Details ===== */

    private String accountNo;
    private String accountHolderName;
    private String studentBankName;
    private String ifsc;

    private Boolean active;

}
