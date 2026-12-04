package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamAttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkExamMarksEntryDto {

    @NotNull(message = "Student enrollment ID is required")
    private Long studentClassId;

    @NotNull(message = "Attendance status is required")
    private ExamAttendanceStatus attendanceStatus;

    private BigDecimal theoryMarks;

    private BigDecimal practicalMarks;

    @Size(max = 200, message = "Remarks must not exceed 200 characters")
    private String remarks;
}
