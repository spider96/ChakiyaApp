package com.school.schoolMngCore.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassAttendanceStatsDto {

    private Long schoolClassId;
    private String className;
    private String section;
    private String academicYear;
    private long totalStudents;
    private long totalRecords;
    private long presentCount;
    private long absentCount;
    private long leaveCount;
    private long lateCount;
    private long halfDayCount;
    private double attendancePercentage;
}
