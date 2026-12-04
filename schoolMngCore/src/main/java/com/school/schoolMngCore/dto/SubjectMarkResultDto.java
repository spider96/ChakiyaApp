package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamAttendanceStatus;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectMarkResultDto {

    private Long examSubjectId;
    private String subjectName;
    private String subjectCode;
    private ExamAttendanceStatus attendanceStatus;
    private BigDecimal theoryMaxMarks;
    private BigDecimal practicalMaxMarks;
    private BigDecimal maxMarks;
    private BigDecimal passingMarks;
    private BigDecimal theoryPassingMarks;
    private BigDecimal practicalPassingMarks;
    private BigDecimal theoryMarks;
    private BigDecimal practicalMarks;
    private BigDecimal totalMarks;
    private String grade;
    private boolean passed;
}
