package com.school.schoolMngCore.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "notices")
@Getter
@Setter
public class Notice extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "schoolId", nullable = false)
    private School school;

    private String title;

    @Column(length = 300)
    private String shortDescription;

    @Column(length = 2000)
    private String description;

    private LocalDate validTill;
}
