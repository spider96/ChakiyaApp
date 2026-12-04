package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.*;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

    void markAttendance(Long schoolId, AttendanceReqDto dto);

    BulkAttendanceResultDto markBulkAttendance(Long schoolId, Long classId, LocalDate date, List<AttendanceReqDto> dtos);

    AttendanceDto updateAttendance(Long schoolId, Long attendanceId, AttendanceReqDto dto);

    List<AttendanceDto> getAttendanceByClassAndDate(Long schoolId, Long classId, LocalDate date);

    List<AttendanceSheetItemDto> getClassAttendanceSheet(Long schoolId, Long classId, LocalDate date);

    List<AttendanceDto> getAttendanceByStudent(Long schoolId, Long studentId);

    List<AttendanceDto> getAttendanceByStudentAndDateRange(Long schoolId, Long studentId, LocalDate startDate, LocalDate endDate);

    // Summaries
    AttendanceSummaryDto getStudentAttendanceSummary(Long schoolId, Long studentId, LocalDate startDate, LocalDate endDate);

    AttendanceSummaryDto getClassAttendanceSummary(Long schoolId, Long classId, LocalDate startDate, LocalDate endDate);

    AttendanceSummaryDto getSchoolAttendanceSummary(Long schoolId, LocalDate startDate, LocalDate endDate);

    // Monthly summaries
    AttendanceSummaryDto getMonthlyAttendanceSummaryForStudent(Long schoolId, Long studentId, int year);

    AttendanceSummaryDto getMonthlyAttendanceSummaryForClass(Long schoolId, Long classId, int year);

    AttendanceSummaryDto getMonthlyAttendanceSummaryForSchool(Long schoolId, int year);

    // Stats breakdowns
    List<ClassAttendanceStatsDto> getClassWiseMonthlyStats(Long schoolId, int month, int year);

    List<StudentAttendanceStatsDto> getStudentWiseMonthlyStats(Long schoolId, Long classId, int month, int year);

    void deleteAttendance(Long schoolId, Long attendanceId);
}
