package com.school.schoolMngCore.dto;

import java.time.LocalDate;

public class AttendanceRespDto {

    private Long studentId;
    private Long classId;
    private LocalDate date;
    private boolean present;
}
