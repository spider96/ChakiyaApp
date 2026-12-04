package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class AttendanceReqDto {

    private Long studentId;

    @NotNull(message = "StudentClass ID is required")
    private Long studentClassId;

    private LocalDate attendanceDate;

    @NotNull(message = "Attendance status is required")
    private AttendanceStatus status;

    private String remarks;
}
