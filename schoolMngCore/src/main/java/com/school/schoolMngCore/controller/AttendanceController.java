package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.*;
import com.school.schoolMngCore.service.AttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * REST API for managing student attendance.
 * Supports single/bulk upsert marking, sheet loading, updates, history, and stats.
 */
@Tag(
        name = "Attendance Management",
        description = "Endpoints for marking (upsert), updating, viewing, and summarizing student attendance."
)
@RestController
@RequestMapping("/api/schools/{schoolId}/attendance")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AttendanceController {

    private static final Logger logger = LoggerFactory.getLogger(AttendanceController.class);

    private final AttendanceService attendanceService;

    @Operation(summary = "Mark attendance for a single student")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> markAttendance(
            @PathVariable Long schoolId,
            @Valid @RequestBody AttendanceReqDto dto) {

        logger.info("Marking attendance for studentClassId: {} on date: {}", dto.getStudentClassId(), dto.getAttendanceDate());
        attendanceService.markAttendance(schoolId, dto);
        return ResponseEntity.ok(ApiComResponse.success("Attendance marked successfully"));
    }

    @Operation(
            summary = "Bulk mark/update attendance for a class on a date",
            description = "Upserts attendance records for multiple students in a class on the specified date."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @PostMapping(
            value = "/class/{classId}/bulk",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<BulkAttendanceResultDto>> markBulkAttendance(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam LocalDate date,
            @Valid @RequestBody List<AttendanceReqDto> dtos) {

        logger.info("Bulk upserting attendance for classId: {} on date: {} ({} entries)", classId, date, dtos.size());
        BulkAttendanceResultDto result = attendanceService.markBulkAttendance(schoolId, classId, date, dtos);
        return ResponseEntity.ok(ApiComResponse.success("Bulk attendance saved successfully", result));
    }

    @Operation(summary = "Update an existing attendance record")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @PutMapping(
            value = "/{attendanceId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<AttendanceDto>> updateAttendance(
            @PathVariable Long schoolId,
            @PathVariable Long attendanceId,
            @Valid @RequestBody AttendanceReqDto dto) {

        logger.info("Updating attendance record ID: {} in schoolId: {}", attendanceId, schoolId);
        AttendanceDto updated = attendanceService.updateAttendance(schoolId, attendanceId, dto);
        return ResponseEntity.ok(ApiComResponse.success("Attendance updated successfully", updated));
    }

    @Operation(summary = "Get attendance records for a class on a specific date")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(value = "/class/{classId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<AttendanceDto>>> getAttendanceByClassAndDate(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam LocalDate date) {

        logger.info("Fetching attendance for classId: {} on date: {}", classId, date);
        List<AttendanceDto> attendance = attendanceService.getAttendanceByClassAndDate(schoolId, classId, date);
        return ResponseEntity.ok(ApiComResponse.success("Attendance fetched successfully", attendance));
    }

    @Operation(
            summary = "Get attendance marking sheet for a class on a date",
            description = "Returns all active enrolled students merged with any already-marked attendance for the date."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(value = "/class/{classId}/sheet", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<AttendanceSheetItemDto>>> getClassAttendanceSheet(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam LocalDate date) {

        logger.info("Fetching attendance sheet for classId: {} on date: {}", classId, date);
        List<AttendanceSheetItemDto> sheet = attendanceService.getClassAttendanceSheet(schoolId, classId, date);
        return ResponseEntity.ok(ApiComResponse.success("Attendance sheet fetched successfully", sheet));
    }

    @Operation(summary = "Get attendance history for a student (optional date range)")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    @GetMapping(value = "/student/{studentId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<AttendanceDto>>> getAttendanceByStudent(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {

        logger.info("Fetching attendance history for studentId: {}", studentId);
        List<AttendanceDto> history = (startDate != null && endDate != null)
                ? attendanceService.getAttendanceByStudentAndDateRange(schoolId, studentId, startDate, endDate)
                : attendanceService.getAttendanceByStudent(schoolId, studentId);
        return ResponseEntity.ok(ApiComResponse.success("Attendance history fetched", history));
    }

    @Operation(summary = "Get attendance summary for a student in a date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    @GetMapping(value = "/student/{studentId}/summary", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<AttendanceSummaryDto>> getStudentAttendanceSummary(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        AttendanceSummaryDto summary = attendanceService.getStudentAttendanceSummary(schoolId, studentId, startDate, endDate);
        return ResponseEntity.ok(ApiComResponse.success("Student summary fetched", summary));
    }

    @Operation(summary = "Get attendance summary for a class in a date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(value = "/class/{classId}/summary/range", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<AttendanceSummaryDto>> getClassAttendanceSummaryRange(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        AttendanceSummaryDto summary = attendanceService.getClassAttendanceSummary(schoolId, classId, startDate, endDate);
        return ResponseEntity.ok(ApiComResponse.success("Class summary fetched", summary));
    }

    @Operation(summary = "Get school-wide attendance summary in a date range")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(value = "/summary/range", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<AttendanceSummaryDto>> getSchoolAttendanceSummaryRange(
            @PathVariable Long schoolId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        AttendanceSummaryDto summary = attendanceService.getSchoolAttendanceSummary(schoolId, startDate, endDate);
        return ResponseEntity.ok(ApiComResponse.success("School summary fetched", summary));
    }

    @Operation(summary = "Get monthly attendance breakdown for a student")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    @GetMapping(value = "/student/{studentId}/monthly", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<AttendanceSummaryDto>> getMonthlyStudentSummary(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @RequestParam int year) {

        AttendanceSummaryDto summary = attendanceService.getMonthlyAttendanceSummaryForStudent(schoolId, studentId, year);
        return ResponseEntity.ok(ApiComResponse.success("Monthly student summary fetched", summary));
    }

    @Operation(summary = "Get monthly attendance breakdown for a class")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(value = "/class/{classId}/monthly", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<AttendanceSummaryDto>> getMonthlyClassSummary(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam int year) {

        AttendanceSummaryDto summary = attendanceService.getMonthlyAttendanceSummaryForClass(schoolId, classId, year);
        return ResponseEntity.ok(ApiComResponse.success("Monthly class summary fetched", summary));
    }

    @Operation(summary = "Get monthly attendance breakdown for the entire school")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(value = "/monthly", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<AttendanceSummaryDto>> getMonthlySchoolSummary(
            @PathVariable Long schoolId,
            @RequestParam int year) {

        AttendanceSummaryDto summary = attendanceService.getMonthlyAttendanceSummaryForSchool(schoolId, year);
        return ResponseEntity.ok(ApiComResponse.success("Monthly school summary fetched", summary));
    }

    @Operation(summary = "Get class-wise attendance statistics for a month and year")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(value = "/stats/classes", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<ClassAttendanceStatsDto>>> getClassWiseMonthlyStats(
            @PathVariable Long schoolId,
            @RequestParam int month,
            @RequestParam int year) {

        List<ClassAttendanceStatsDto> stats = attendanceService.getClassWiseMonthlyStats(schoolId, month, year);
        return ResponseEntity.ok(ApiComResponse.success("Class-wise stats fetched", stats));
    }

    @Operation(summary = "Get student-wise attendance statistics in a class for a month and year")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(value = "/class/{classId}/students/monthly", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<StudentAttendanceStatsDto>>> getStudentWiseMonthlyStats(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam int month,
            @RequestParam int year) {

        List<StudentAttendanceStatsDto> stats = attendanceService.getStudentWiseMonthlyStats(schoolId, classId, month, year);
        return ResponseEntity.ok(ApiComResponse.success("Student-wise stats fetched", stats));
    }

    @Operation(summary = "Delete an attendance record (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{attendanceId}")
    public ResponseEntity<ApiComResponse<Void>> deleteAttendance(
            @PathVariable Long schoolId,
            @PathVariable Long attendanceId) {

        logger.warn("Deleting attendance id: {} in schoolId: {}", attendanceId, schoolId);
        attendanceService.deleteAttendance(schoolId, attendanceId);
        return ResponseEntity.ok(ApiComResponse.success("Attendance deleted successfully"));
    }
}
