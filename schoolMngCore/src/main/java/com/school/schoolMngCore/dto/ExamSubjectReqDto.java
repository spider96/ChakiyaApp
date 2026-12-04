package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamSubjectReqDto {

    @NotNull(message = "Subject ID is required")
    private Long subjectId;

    private LocalDate examDate;

    private LocalTime startTime;

    private LocalTime endTime;

    @NotNull(message = "Theory max marks is required")
    @DecimalMin(value = "0.00", message = "Theory max marks must be >= 0")
    private BigDecimal theoryMaxMarks;

    @NotNull(message = "Practical max marks is required")
    @DecimalMin(value = "0.00", message = "Practical max marks must be >= 0")
    private BigDecimal practicalMaxMarks;

    @NotNull(message = "Passing marks is required")
    @DecimalMin(value = "0.00", message = "Passing marks must be >= 0")
    private BigDecimal passingMarks;

    @DecimalMin(value = "0.00", message = "Theory passing marks must be >= 0")
    private BigDecimal theoryPassingMarks;

    @DecimalMin(value = "0.00", message = "Practical passing marks must be >= 0")
    private BigDecimal practicalPassingMarks;
}
