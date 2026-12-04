package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class ExamReqDto {

    @NotNull
    private Long schoolId;

    @NotBlank
    private String name; // Mid-term, Final

    private LocalDate examDate;
}
