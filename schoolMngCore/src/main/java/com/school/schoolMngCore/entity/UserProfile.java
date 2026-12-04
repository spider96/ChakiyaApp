package com.school.schoolMngCore.entity;

import com.school.schoolMngCore.constants.Gender;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;


@Entity
@Table(name = "user_profiles")
@Getter
@Setter
public class UserProfile {

    /* ================= Basic Identity ================= */

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    private String name;
    @Enumerated(EnumType.STRING)
    private Gender gender;
    private LocalDate dateOfBirth;
    private String socialCategory;
    private String religion;
    private String mobileNumber;
    private String aadhaarNumber;
    private String email;
    private String imageUrl;

    /* ================= Appointment Details ================= */

    private String teacherType;           // TRE-2
    private String natureOfAppointment;   // School Teacher (BPSC)
    private LocalDate dateOfJoiningService;
    private String classCategory;          // GT (11-12)
    private String appointedSubject;
    private String bpscRollNumber;

    /* ================= Posting Details ================= */

    private String postingDistrict;
    private String postingBlock;
    private String cluster;
    private String schoolName;
    private String appointmentLevel;
    private String appointingAuthority;
    private LocalDate currentSchoolJoiningDate;

    /* ================= Personal Information ================= */

    private String panNumber;
    private String fatherName;
    private String motherName;
    private String maritalStatus;
    private String bloodGroup;
    private String appointmentCategory;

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
