package com.school.schoolMngCore.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyAttendanceSummary {
    private int year;
    private int month;
    private long totalDays;
    private long presentCount;
    private long absentCount;
    private long leaveCount;
    private double attendancePercentage;
}