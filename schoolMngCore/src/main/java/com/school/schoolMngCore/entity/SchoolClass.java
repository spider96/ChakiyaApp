package com.school.schoolMngCore.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "school_classes",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"school_id", "class_name", "section", "academic_year"})
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SchoolClass extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    private String className;   // e.g., "10"
    private String section;     // e.g., "A"
    private String academicYear; // e.g., "2023-2024"
    private boolean active;
   // private String description; // Optional: added for enterprise (e.g., "Science Stream")
    //private Integer capacity;   // Optional: added for enterprise (max students)
   // private LocalDateTime startDate; // Optional: academic start
   // private LocalDateTime endDate;   // Optional: academic end
}