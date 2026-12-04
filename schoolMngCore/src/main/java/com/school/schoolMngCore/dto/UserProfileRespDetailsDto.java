package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.constants.Gender;
import lombok.Data;

import java.time.LocalDate;

@Data
public class UserProfileRespDetailsDto {

    /* ================= Basic Identity ================= */
    private Long id;
    private Long userId;           // instead of full User object
    private Long schoolId;         // instead of full School object
    private String username;
    private String role;
    private Boolean enabled;

    private String name;
    private String gender;         // "MALE", "FEMALE", "OTHER" (string representation)
    private LocalDate dateOfBirth;
    private String socialCategory;
    private String religion;
    private String mobileNumber;
    private String aadhaarNumber;
    private String email;
    private String imageUrl;

    /* ================= Appointment Details ================= */
    private String teacherType;           // e.g. TRE-2
    private String natureOfAppointment;   // e.g. School Teacher (BPSC)
    private LocalDate dateOfJoiningService;
    private String classCategory;         // e.g. GT (11-12)
    private String appointedSubject;
    private String bpscRollNumber;

    /* ================= Posting Details ================= */
    private String postingDistrict;
    private String postingBlock;
    private String cluster;
    private String schoolName;            // repeated here for convenience
    private String appointmentLevel;
    private String appointingAuthority;
    private LocalDate currentSchoolJoiningDate;
    private String appointmentCategory;

    /* ================= Personal Information ================= */
    private String panNumber;
    private String fatherName;
    private String motherName;
    private String maritalStatus;
    private String bloodGroup;

    /* ================= Permanent Address ================= */
    private String permanentAddressLine1;
    private String permanentDistrict;
    private String permanentPinCode;
    private String permanentState;

    /* ================= Current Address ================= */
    private String currentAddressLine1;
    private String currentDistrict;
    private String currentPinCode;
    private String currentState;
}