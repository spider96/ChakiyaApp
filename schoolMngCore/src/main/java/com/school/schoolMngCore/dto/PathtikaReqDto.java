package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class PathtikaReqDto {

    @NotNull
    private Long teacherId;

    @NotNull
    private Long classId;

    @NotBlank
    private String subject;

    @NotBlank
    private String topic;

    private LocalDate taughtOn;
}
