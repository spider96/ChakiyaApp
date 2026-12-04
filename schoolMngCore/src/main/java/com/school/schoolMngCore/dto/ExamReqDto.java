package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamReqDto {

    private Long schoolId;

    @NotBlank(message = "Exam name is required")
    @Size(max = 150, message = "Exam name must not exceed 150 characters")
    private String name;

    private ExamType examType;

    @NotBlank(message = "Academic year is required")
    @Size(max = 30, message = "Academic year must not exceed 30 characters")
    private String academicYear;

    private LocalDate examDate;

    private LocalDate startDate;

    private LocalDate endDate;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;
}
