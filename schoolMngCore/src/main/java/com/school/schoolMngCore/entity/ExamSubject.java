package com.school.schoolMngCore.entity;

import com.school.schoolMngCore.enums.MarksEntryStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(
        name = "exam_subjects",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"exam_class_id", "subject_id"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamSubject extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_class_id", nullable = false)
    private ExamClass examClass;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false, length = 100)
    private String subjectName;

    @Column(length = 30)
    private String subjectCode;

    private LocalDate examDate;

    private LocalTime startTime;

    private LocalTime endTime;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal theoryMaxMarks;

    @Builder.Default
    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal practicalMaxMarks = BigDecimal.ZERO;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal maxMarks;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal passingMarks;

    @Column(precision = 6, scale = 2)
    private BigDecimal theoryPassingMarks;

    @Column(precision = 6, scale = 2)
    private BigDecimal practicalPassingMarks;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MarksEntryStatus marksStatus = MarksEntryStatus.PENDING;

    private String submittedBy;

    private LocalDateTime submittedAt;
}
