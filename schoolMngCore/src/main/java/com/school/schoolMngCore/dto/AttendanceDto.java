package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.AttendanceStatus;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceDto {

    private Long id;

    private Long studentClassId;

    private Long studentId;
    private String studentName;
    private String rollNumber;

    private Long schoolClassId;
    private String className;
    private String section;

    private LocalDate attendanceDate;

    private AttendanceStatus status;

    private String remarks;
}
