package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.MarksEntryStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamSubjectRespDto {

    private Long id;
    private Long examClassId;
    private Long subjectId;
    private String subjectName;
    private String subjectCode;
    private LocalDate examDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal theoryMaxMarks;
    private BigDecimal practicalMaxMarks;
    private BigDecimal maxMarks;
    private BigDecimal passingMarks;
    private BigDecimal theoryPassingMarks;
    private BigDecimal practicalPassingMarks;
    private MarksEntryStatus marksStatus;
    private String submittedBy;
    private LocalDateTime submittedAt;
    private long enteredCount;
    private long totalStudents;
}
