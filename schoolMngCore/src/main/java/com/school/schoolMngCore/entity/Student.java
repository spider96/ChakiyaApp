package com.school.schoolMngCore.entity;

import com.school.schoolMngCore.constants.Gender;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;


@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student extends BaseAuditEntity{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;


    private boolean aadhar;

    @Column(name = "aadhar_number", unique = true)
    private String aadharNumber;

    @Column(nullable = false)
    private String name;

    private LocalDate dateOfBirth;
    private String fatherName;
    private String motherName;
    @Enumerated(EnumType.STRING)
    private Gender gender;
    private String socialCategory;
    private String religion;
    private String studentAddress;
    private String mobileNumber;
    private String email;
    private String image;

    private String district;

    private String block;

    private String admissionNumber;
    private LocalDate dateOfAdmission;

    /// //// Banking
    private String accountNo;
    private String accountHolderName;
    private String studentBankName;
    private String ifsc;

    @Builder.Default
    private boolean active = true;

    private LocalDateTime deletedAt;
    private String deletedBy;
}
