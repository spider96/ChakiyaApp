package com.school.schoolMngCore.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "schools")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class School extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long schoolId;

    @Column(nullable = false)
    private String schoolName;

    @Column(nullable = false)
    private String code;

    private String contactEmail;

    private String contactPhone;

    private String affiliation;

    private String address;
}
