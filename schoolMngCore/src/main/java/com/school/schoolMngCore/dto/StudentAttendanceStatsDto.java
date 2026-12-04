package com.school.schoolMngCore.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAttendanceStatsDto {

    private Long studentId;
    private Long studentClassId;
    private String studentName;
    private String rollNumber;
    private long totalRecords;
    private long presentCount;
    private long absentCount;
    private long leaveCount;
    private long lateCount;
    private long halfDayCount;
    private double attendancePercentage;
}
