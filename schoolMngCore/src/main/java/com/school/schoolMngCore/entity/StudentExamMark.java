package com.school.schoolMngCore.entity;

import com.school.schoolMngCore.enums.ExamAttendanceStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(
        name = "student_exam_marks",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"exam_subject_id", "student_class_id"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentExamMark extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_subject_id", nullable = false)
    private ExamSubject examSubject;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_class_id", nullable = false)
    private StudentClass studentClass;

    @Column(precision = 6, scale = 2)
    private BigDecimal theoryMarks;

    @Column(precision = 6, scale = 2)
    private BigDecimal practicalMarks;

    @Column(precision = 6, scale = 2)
    private BigDecimal totalMarks;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExamAttendanceStatus attendanceStatus = ExamAttendanceStatus.PRESENT;

    @Column(length = 200)
    private String remarks;

    private String enteredBy;

    private String updatedBy;
}
