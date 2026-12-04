package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamScheduleItemDto {

    private Long examId;
    private String examName;
    private ExamType examType;
    private String academicYear;
    private Long examClassId;
    private String className;
    private String section;
    private Long examSubjectId;
    private String subjectName;
    private String subjectCode;
    private LocalDate examDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal theoryMaxMarks;
    private BigDecimal practicalMaxMarks;
    private BigDecimal maxMarks;
    private BigDecimal passingMarks;
}
