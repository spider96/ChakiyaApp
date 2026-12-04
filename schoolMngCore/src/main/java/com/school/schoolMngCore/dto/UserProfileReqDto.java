package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.constants.Gender;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileReqDto {

    /* ================= Identity ================= */

    private Long userId;

    private Long schoolId;

    @NotBlank(message = "Name is required")
    private String name;

    private Gender gender;

    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    private String socialCategory;

    private String religion;

    @Pattern(
        regexp = "^[0-9]{10}$",
        message = "Mobile number must be 10 digits"
    )
    private String mobileNumber;

    @Pattern(
        regexp = "^[0-9]{12}$",
        message = "Aadhaar number must be 12 digits"
    )
    private String aadhaarNumber;

    @Email(message = "Email should be valid")
    private String email;

    private String imageUrl;

    /* ================= Appointment Details ================= */

    private String teacherType;              // TRE-2

    private String natureOfAppointment;      // School Teacher (BPSC)

    @PastOrPresent(message = "Date of joining cannot be in the future")
    private LocalDate dateOfJoiningService;

    private String classCategory;             // GT (11-12)

    private String appointedSubject;

    private String bpscRollNumber;

    /* ================= Posting Details ================= */

    private String postingDistrict;

    private String postingBlock;

    private String cluster;

    private String schoolName;

    private String appointmentLevel;

    private String appointingAuthority;

    @PastOrPresent(message = "Joining date cannot be in the future")
    private LocalDate currentSchoolJoiningDate;

    /* ================= Personal Information ================= */

    @Pattern(
        regexp = "^[A-Z]{5}[0-9]{4}[A-Z]{1}$",
        message = "Invalid PAN number"
    )
    private String panNumber;

    private String fatherName;

    private String motherName;

    private String maritalStatus;

    private String bloodGroup;

    private String appointmentCategory;

    /* ================= Permanent Address ================= */

    private String permanentAddressLine1;

    private String permanentDistrict;

    @Pattern(
        regexp = "^[0-9]{6}$",
        message = "PIN code must be 6 digits"
    )
    private String permanentPinCode;

    private String permanentState;

    /* ================= Current Address ================= */

    private String currentAddressLine1;

    private String currentDistrict;

    @Pattern(
        regexp = "^[0-9]{6}$",
        message = "PIN code must be 6 digits"
    )
    private String currentPinCode;

    private String currentState;
}
