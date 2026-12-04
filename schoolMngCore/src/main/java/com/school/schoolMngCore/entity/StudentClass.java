package com.school.schoolMngCore.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "student_classes",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"student_id", "school_class_id"}),
                @UniqueConstraint(columnNames = { "school_class_id","roll_number"})
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StudentClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;

    private String rollNumber;

    private boolean active;
}
