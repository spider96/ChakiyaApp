package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.*;
import com.school.schoolMngCore.entity.Attendance;
import com.school.schoolMngCore.entity.SchoolClass;
import com.school.schoolMngCore.entity.Student;
import com.school.schoolMngCore.entity.StudentClass;
import com.school.schoolMngCore.enums.AttendanceStatus;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.mapper.AttendanceMapper;
import com.school.schoolMngCore.repository.*;
import com.school.schoolMngCore.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private static final Logger logger = LoggerFactory.getLogger(AttendanceServiceImpl.class);

    private final AttendanceRepository attendanceRepository;
    private final StudentClassRepository studentClassRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SchoolRepository schoolRepository;
    private final StudentRepository studentRepository;
    private final AttendanceMapper attendanceMapper;

    @Override
    @Transactional
    public void markAttendance(Long schoolId, AttendanceReqDto dto) {
        logger.info("Marking attendance for studentClassId: {} on date: {}", dto.getStudentClassId(), dto.getAttendanceDate());

        validateAttendanceRequest(dto);

        StudentClass studentClass = getStudentClassOrThrow(dto.getStudentClassId());
        validateSchoolOwnership(studentClass.getSchoolClass(), schoolId);

        if (attendanceRepository.existsByStudentClassIdAndAttendanceDate(
                studentClass.getId(), dto.getAttendanceDate())) {
            throw new BadRequestException("Attendance already marked for this date");
        }

        Attendance attendance = attendanceMapper.toEntity(dto);
        attendance.setStudentClass(studentClass);
        attendanceRepository.save(attendance);
    }

    @Override
    @Transactional
    public BulkAttendanceResultDto markBulkAttendance(Long schoolId, Long classId, LocalDate date, List<AttendanceReqDto> dtos) {
        logger.info("Bulk upserting attendance for classId: {} on date: {} ({} entries)", classId, date, dtos.size());

        if (date == null) {
            throw new BadRequestException("Attendance date is required");
        }

        SchoolClass schoolClass = getSchoolClassOrThrow(classId);
        validateSchoolOwnership(schoolClass, schoolId);

        int createdCount = 0;
        int updatedCount = 0;

        for (AttendanceReqDto dto : dtos) {
            if (dto.getStudentClassId() == null || dto.getStatus() == null) {
                throw new BadRequestException("StudentClass ID and status are required for each entry");
            }

            StudentClass studentClass = getStudentClassOrThrow(dto.getStudentClassId());
            if (!studentClass.getSchoolClass().getId().equals(classId)) {
                throw new BadRequestException("Enrollment ID " + dto.getStudentClassId() + " does not belong to class ID: " + classId);
            }
            validateSchoolOwnership(studentClass.getSchoolClass(), schoolId);

            Optional<Attendance> existingOpt = attendanceRepository.findByStudentClassIdAndAttendanceDate(
                    studentClass.getId(), date);

            if (existingOpt.isPresent()) {
                Attendance existing = existingOpt.get();
                existing.setStatus(dto.getStatus());
                if (dto.getRemarks() != null) {
                    existing.setRemarks(dto.getRemarks());
                }
                attendanceRepository.save(existing);
                updatedCount++;
            } else {
                Attendance created = Attendance.builder()
                        .studentClass(studentClass)
                        .attendanceDate(date)
                        .status(dto.getStatus())
                        .remarks(dto.getRemarks())
                        .build();
                attendanceRepository.save(created);
                createdCount++;
            }
        }

        return BulkAttendanceResultDto.builder()
                .totalProcessed(createdCount + updatedCount)
                .createdCount(createdCount)
                .updatedCount(updatedCount)
                .build();
    }

    @Override
    @Transactional
    public AttendanceDto updateAttendance(Long schoolId, Long attendanceId, AttendanceReqDto dto) {
        logger.info("Updating attendance id: {} in schoolId: {}", attendanceId, schoolId);

        Attendance existing = getAttendanceOrThrow(attendanceId);
        validateSchoolOwnership(existing.getStudentClass().getSchoolClass(), schoolId);

        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        if (dto.getRemarks() != null) {
            existing.setRemarks(dto.getRemarks());
        }
        if (dto.getAttendanceDate() != null) {
            existing.setAttendanceDate(dto.getAttendanceDate());
        }

        Attendance updated = attendanceRepository.save(existing);
        return attendanceMapper.toDto(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceDto> getAttendanceByClassAndDate(Long schoolId, Long classId, LocalDate date) {
        logger.info("Fetching attendance for classId: {} on date: {}", classId, date);

        SchoolClass schoolClass = getSchoolClassOrThrow(classId);
        validateSchoolOwnership(schoolClass, schoolId);

        return attendanceRepository.findByStudentClassSchoolClassIdAndAttendanceDate(classId, date)
                .stream()
                .map(attendanceMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceSheetItemDto> getClassAttendanceSheet(Long schoolId, Long classId, LocalDate date) {
        logger.info("Building attendance sheet for classId: {} on date: {}", classId, date);

        SchoolClass schoolClass = getSchoolClassOrThrow(classId);
        validateSchoolOwnership(schoolClass, schoolId);

        List<StudentClass> enrollments = studentClassRepository.findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(classId);
        List<Attendance> existingRecords = attendanceRepository.findByStudentClassSchoolClassIdAndAttendanceDate(classId, date);

        Map<Long, Attendance> byEnrollmentId = existingRecords.stream()
                .collect(Collectors.toMap(
                        a -> a.getStudentClass().getId(),
                        a -> a,
                        (a, b) -> a
                ));

        return enrollments.stream()
                .filter(e -> e.getStudent() != null && e.getStudent().isActive())
                .map(enrollment -> {
                    Attendance record = byEnrollmentId.get(enrollment.getId());
                    return AttendanceSheetItemDto.builder()
                            .studentClassId(enrollment.getId())
                            .studentId(enrollment.getStudent().getId())
                            .studentName(enrollment.getStudent().getName())
                            .rollNumber(enrollment.getRollNumber())
                            .attendanceId(record != null ? record.getId() : null)
                            .status(record != null ? record.getStatus() : AttendanceStatus.PRESENT)
                            .remarks(record != null ? record.getRemarks() : null)
                            .marked(record != null)
                            .build();
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceDto> getAttendanceByStudent(Long schoolId, Long studentId) {
        logger.info("Fetching full attendance history for studentId: {}", studentId);
        validateStudentOwnership(schoolId, studentId);

        return attendanceRepository.findByStudentClassStudentId(studentId)
                .stream()
                .map(attendanceMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceDto> getAttendanceByStudentAndDateRange(Long schoolId, Long studentId, LocalDate startDate, LocalDate endDate) {
        logger.info("Fetching attendance for studentId: {} from {} to {}", studentId, startDate, endDate);
        validateStudentOwnership(schoolId, studentId);
        validateDateRange(startDate, endDate);

        return attendanceRepository.findByStudentClassStudentIdAndAttendanceDateBetween(studentId, startDate, endDate)
                .stream()
                .map(attendanceMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSummaryDto getStudentAttendanceSummary(Long schoolId, Long studentId, LocalDate startDate, LocalDate endDate) {
        logger.info("Generating attendance summary for studentId: {} from {} to {}", studentId, startDate, endDate);
        validateStudentOwnership(schoolId, studentId);
        validateDateRange(startDate, endDate);

        List<Object[]> results = attendanceRepository.getAttendanceSummaryByStudentAndDateRange(studentId, startDate, endDate);
        return buildSummaryDto(studentId, startDate, endDate, results);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSummaryDto getClassAttendanceSummary(Long schoolId, Long classId, LocalDate startDate, LocalDate endDate) {
        logger.info("Generating class attendance summary for classId: {} from {} to {}", classId, startDate, endDate);
        SchoolClass schoolClass = getSchoolClassOrThrow(classId);
        validateSchoolOwnership(schoolClass, schoolId);
        validateDateRange(startDate, endDate);

        List<Object[]> results = attendanceRepository.getClassAttendanceSummaryByDateRange(classId, startDate, endDate);
        return buildSummaryDto(classId, startDate, endDate, results);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSummaryDto getSchoolAttendanceSummary(Long schoolId, LocalDate startDate, LocalDate endDate) {
        logger.info("Generating school attendance summary for schoolId: {} from {} to {}", schoolId, startDate, endDate);
        ensureSchoolExists(schoolId);
        validateDateRange(startDate, endDate);

        List<Object[]> results = attendanceRepository.getSchoolAttendanceSummaryByDateRange(schoolId, startDate, endDate);
        return buildSummaryDto(schoolId, startDate, endDate, results);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSummaryDto getMonthlyAttendanceSummaryForStudent(Long schoolId, Long studentId, int year) {
        logger.info("Generating monthly attendance summary for studentId: {} in year {}", studentId, year);
        validateStudentOwnership(schoolId, studentId);

        List<MonthlyAttendanceSummary> monthlySummaries = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            AttendanceSummaryDto monthly = getStudentAttendanceSummary(schoolId, studentId, start, end);
            monthlySummaries.add(toMonthlySummary(year, month, monthly));
        }

        return AttendanceSummaryDto.builder()
                .id(studentId)
                .monthlyBreakdowns(monthlySummaries)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSummaryDto getMonthlyAttendanceSummaryForClass(Long schoolId, Long classId, int year) {
        logger.info("Generating monthly attendance summary for classId: {} in year {}", classId, year);
        SchoolClass schoolClass = getSchoolClassOrThrow(classId);
        validateSchoolOwnership(schoolClass, schoolId);

        List<MonthlyAttendanceSummary> monthlySummaries = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            AttendanceSummaryDto monthly = getClassAttendanceSummary(schoolId, classId, start, end);
            monthlySummaries.add(toMonthlySummary(year, month, monthly));
        }

        return AttendanceSummaryDto.builder()
                .id(classId)
                .monthlyBreakdowns(monthlySummaries)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSummaryDto getMonthlyAttendanceSummaryForSchool(Long schoolId, int year) {
        logger.info("Generating monthly attendance summary for schoolId: {} in year {}", schoolId, year);
        ensureSchoolExists(schoolId);

        List<MonthlyAttendanceSummary> monthlySummaries = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            AttendanceSummaryDto monthly = getSchoolAttendanceSummary(schoolId, start, end);
            monthlySummaries.add(toMonthlySummary(year, month, monthly));
        }

        return AttendanceSummaryDto.builder()
                .id(schoolId)
                .monthlyBreakdowns(monthlySummaries)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassAttendanceStatsDto> getClassWiseMonthlyStats(Long schoolId, int month, int year) {
        logger.info("Generating class-wise monthly stats for schoolId: {}, month: {}, year: {}", schoolId, month, year);
        ensureSchoolExists(schoolId);
        validateMonthYear(month, year);

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        List<SchoolClass> classes = schoolClassRepository.findBySchool_SchoolIdAndActiveTrue(schoolId);
        List<Object[]> rows = attendanceRepository.getClassWiseAttendanceSummaryBySchoolAndDateRange(schoolId, start, end);

        Map<Long, Map<AttendanceStatus, Long>> countsByClass = new HashMap<>();
        for (Object[] row : rows) {
            Long cId = (Long) row[0];
            AttendanceStatus status = (AttendanceStatus) row[1];
            Long count = (Long) row[2];
            countsByClass.computeIfAbsent(cId, k -> new EnumMap<>(AttendanceStatus.class)).put(status, count);
        }

        return classes.stream()
                .map(sc -> {
                    Map<AttendanceStatus, Long> statusCounts = countsByClass.getOrDefault(sc.getId(), Collections.emptyMap());
                    long totalStudents = studentClassRepository.countActiveStudentsInClass(sc.getId());
                    long present = statusCounts.getOrDefault(AttendanceStatus.PRESENT, 0L);
                    long late = statusCounts.getOrDefault(AttendanceStatus.LATE, 0L);
                    long halfDay = statusCounts.getOrDefault(AttendanceStatus.HALF_DAY, 0L);
                    long absent = statusCounts.getOrDefault(AttendanceStatus.ABSENT, 0L);
                    long leave = statusCounts.getOrDefault(AttendanceStatus.LEAVE, 0L);
                    long effectivePresent = present + late + halfDay;
                    long totalRecords = effectivePresent + absent + leave;

                    return ClassAttendanceStatsDto.builder()
                            .schoolClassId(sc.getId())
                            .className(sc.getClassName())
                            .section(sc.getSection())
                            .academicYear(sc.getAcademicYear())
                            .totalStudents(totalStudents)
                            .totalRecords(totalRecords)
                            .presentCount(effectivePresent)
                            .absentCount(absent)
                            .leaveCount(leave)
                            .lateCount(late)
                            .halfDayCount(halfDay)
                            .attendancePercentage(calculatePercentage(effectivePresent, totalRecords))
                            .build();
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentAttendanceStatsDto> getStudentWiseMonthlyStats(Long schoolId, Long classId, int month, int year) {
        logger.info("Generating student-wise monthly stats for classId: {}, month: {}, year: {}", classId, month, year);
        SchoolClass schoolClass = getSchoolClassOrThrow(classId);
        validateSchoolOwnership(schoolClass, schoolId);
        validateMonthYear(month, year);

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        List<StudentClass> enrollments = studentClassRepository.findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(classId);
        List<Object[]> rows = attendanceRepository.getStudentWiseAttendanceSummaryByClassAndDateRange(classId, start, end);

        Map<Long, Map<AttendanceStatus, Long>> countsByStudent = new HashMap<>();
        for (Object[] row : rows) {
            Long sId = (Long) row[0];
            AttendanceStatus status = (AttendanceStatus) row[1];
            Long count = (Long) row[2];
            countsByStudent.computeIfAbsent(sId, k -> new EnumMap<>(AttendanceStatus.class)).put(status, count);
        }

        return enrollments.stream()
                .filter(e -> e.getStudent() != null && e.getStudent().isActive())
                .map(enrollment -> {
                    Long sId = enrollment.getStudent().getId();
                    Map<AttendanceStatus, Long> statusCounts = countsByStudent.getOrDefault(sId, Collections.emptyMap());
                    long present = statusCounts.getOrDefault(AttendanceStatus.PRESENT, 0L);
                    long late = statusCounts.getOrDefault(AttendanceStatus.LATE, 0L);
                    long halfDay = statusCounts.getOrDefault(AttendanceStatus.HALF_DAY, 0L);
                    long absent = statusCounts.getOrDefault(AttendanceStatus.ABSENT, 0L);
                    long leave = statusCounts.getOrDefault(AttendanceStatus.LEAVE, 0L);
                    long effectivePresent = present + late + halfDay;
                    long totalRecords = effectivePresent + absent + leave;

                    return StudentAttendanceStatsDto.builder()
                            .studentId(sId)
                            .studentClassId(enrollment.getId())
                            .studentName(enrollment.getStudent().getName())
                            .rollNumber(enrollment.getRollNumber())
                            .totalRecords(totalRecords)
                            .presentCount(effectivePresent)
                            .absentCount(absent)
                            .leaveCount(leave)
                            .lateCount(late)
                            .halfDayCount(halfDay)
                            .attendancePercentage(calculatePercentage(effectivePresent, totalRecords))
                            .build();
                })
                .toList();
    }

    @Override
    @Transactional
    public void deleteAttendance(Long schoolId, Long attendanceId) {
        logger.warn("Deleting attendance id: {} in schoolId: {}", attendanceId, schoolId);

        Attendance existing = getAttendanceOrThrow(attendanceId);
        validateSchoolOwnership(existing.getStudentClass().getSchoolClass(), schoolId);
        attendanceRepository.delete(existing);
    }

    // ────────────────────────────────────────────────
    //  Helpers
    // ────────────────────────────────────────────────

    private AttendanceSummaryDto buildSummaryDto(Long id, LocalDate startDate, LocalDate endDate, List<Object[]> results) {
        Map<AttendanceStatus, Long> statusCounts = results.stream()
                .collect(Collectors.toMap(
                        row -> (AttendanceStatus) row[0],
                        row -> (Long) row[1],
                        Long::sum
                ));

        long present = statusCounts.getOrDefault(AttendanceStatus.PRESENT, 0L)
                + statusCounts.getOrDefault(AttendanceStatus.LATE, 0L)
                + statusCounts.getOrDefault(AttendanceStatus.HALF_DAY, 0L);
        long absent = statusCounts.getOrDefault(AttendanceStatus.ABSENT, 0L);
        long leave = statusCounts.getOrDefault(AttendanceStatus.LEAVE, 0L);
        long totalDays = present + absent + leave;

        return AttendanceSummaryDto.builder()
                .id(id)
                .startDate(startDate)
                .endDate(endDate)
                .totalDays(totalDays)
                .presentCount(present)
                .absentCount(absent)
                .leaveCount(leave)
                .statusCounts(statusCounts)
                .attendancePercentage(calculatePercentage(present, totalDays))
                .build();
    }

    private MonthlyAttendanceSummary toMonthlySummary(int year, int month, AttendanceSummaryDto monthly) {
        return MonthlyAttendanceSummary.builder()
                .year(year)
                .month(month)
                .totalDays(monthly.getTotalDays())
                .presentCount(monthly.getPresentCount())
                .absentCount(monthly.getAbsentCount())
                .leaveCount(monthly.getLeaveCount())
                .attendancePercentage(monthly.getAttendancePercentage())
                .build();
    }

    private void validateAttendanceRequest(AttendanceReqDto dto) {
        if (dto.getStudentClassId() == null || dto.getAttendanceDate() == null || dto.getStatus() == null) {
            throw new BadRequestException("StudentClass ID, date, and status are required");
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("Start date and end date are required");
        }
        if (endDate.isBefore(startDate)) {
            throw new BadRequestException("End date cannot be before start date");
        }
    }

    private void validateMonthYear(int month, int year) {
        if (month < 1 || month > 12) {
            throw new BadRequestException("Month must be between 1 and 12");
        }
        if (year < 2000 || year > 2100) {
            throw new BadRequestException("Invalid year: " + year);
        }
    }

    private void ensureSchoolExists(Long schoolId) {
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }
    }

    private void validateStudentOwnership(Long schoolId, Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + studentId));
        if (!student.getSchool().getSchoolId().equals(schoolId)) {
            throw new BadRequestException("Student does not belong to school ID: " + schoolId);
        }
    }

    private StudentClass getStudentClassOrThrow(Long studentClassId) {
        return studentClassRepository.findById(studentClassId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentClass not found with ID: " + studentClassId));
    }

    private SchoolClass getSchoolClassOrThrow(Long classId) {
        return schoolClassRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found with ID: " + classId));
    }

    private Attendance getAttendanceOrThrow(Long attendanceId) {
        return attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance not found with ID: " + attendanceId));
    }

    private void validateSchoolOwnership(SchoolClass schoolClass, Long schoolId) {
        if (!schoolClass.getSchool().getSchoolId().equals(schoolId)) {
            throw new BadRequestException("Class does not belong to school ID: " + schoolId);
        }
    }

    private double calculatePercentage(long present, long total) {
        if (total <= 0) return 0.0;
        return Math.round(((double) present / total * 100.0) * 100.0) / 100.0;
    }
}
