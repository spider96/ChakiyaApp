package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PortalResultLookupReqDto {

    @NotNull(message = "Exam is required")
    private Long examId;

    @NotBlank(message = "Admission number is required")
    private String admissionNumber;

    @NotNull(message = "Date of birth is required")
    private LocalDate dateOfBirth;
}
