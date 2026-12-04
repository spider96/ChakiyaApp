package com.school.schoolMngCore.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "student_exam_results",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"exam_class_id", "student_class_id"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentExamResult extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_class_id", nullable = false)
    private ExamClass examClass;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_class_id", nullable = false)
    private StudentClass studentClass;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal totalMaxMarks;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal totalObtainedMarks;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal percentage;

    @Column(nullable = false, length = 10)
    private String grade;

    @Column(nullable = false, length = 30)
    private String division;

    @Column(nullable = false)
    private boolean passed;

    @Column(nullable = false)
    private int failedSubjectCount;

    private Integer rankInClass;

    private LocalDateTime publishedAt;
}
