package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.AttendanceStatus;
import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryDto {
    // Common fields
    private Long id;  // studentId, classId, schoolId, or null depending on type
    private LocalDate startDate;
    private LocalDate endDate;
    private long totalDays;  // or totalStudents for class/school
    private long presentCount;
    private long absentCount;
    private long leaveCount;
    private double attendancePercentage;

    // Detailed status counts (flexible for all types)
    private Map<AttendanceStatus, Long> statusCounts;

    // For monthly summaries (list of monthly breakdowns)
    private List<MonthlyAttendanceSummary> monthlyBreakdowns;
}