package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.AttendanceStatus;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceSheetItemDto {

    private Long studentClassId;
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private Long attendanceId;
    private AttendanceStatus status;
    private String remarks;
    private boolean marked;
}
