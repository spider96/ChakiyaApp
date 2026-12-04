package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamAttendanceStatus;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamMarksSheetItemDto {

    private Long studentClassId;
    private Long studentId;
    private String rollNumber;
    private String studentName;
    private String admissionNumber;
    private ExamAttendanceStatus attendanceStatus;
    private BigDecimal theoryMarks;
    private BigDecimal practicalMarks;
    private BigDecimal totalMarks;
    private String remarks;
    private boolean marked;
}
