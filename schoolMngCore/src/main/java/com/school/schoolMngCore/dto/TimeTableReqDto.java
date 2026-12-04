package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotNull;

public class TimeTableReqDto {

    @NotNull
    private Long classId;

    @NotNull
    private Long teacherId;

    private String subject;
    private String dayOfWeek; // MONDAY
    private String timeSlot;  // 10:00-11:00
}
