package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.*;
import com.school.schoolMngCore.entity.*;
import com.school.schoolMngCore.enums.AttendanceStatus;
import com.school.schoolMngCore.mapper.AttendanceMapper;
import com.school.schoolMngCore.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceImplTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private StudentClassRepository studentClassRepository;

    @Mock
    private SchoolClassRepository schoolClassRepository;

    @Mock
    private SchoolRepository schoolRepository;

    @Mock
    private StudentRepository studentRepository;

    private AttendanceMapper attendanceMapper;
    private AttendanceServiceImpl attendanceService;

    @BeforeEach
    void setUp() {
        attendanceMapper = Mappers.getMapper(AttendanceMapper.class);
        attendanceService = new AttendanceServiceImpl(
                attendanceRepository,
                studentClassRepository,
                schoolClassRepository,
                schoolRepository,
                studentRepository,
                attendanceMapper
        );
    }

    private School buildSchool(Long id) {
        School school = new School();
        school.setSchoolId(id);
        return school;
    }

    @Test
    void markBulkAttendance_upsertsExistingAndCreatesNewRecords() {
        School school = buildSchool(2L);
        SchoolClass schoolClass = SchoolClass.builder().id(10L).school(school).className("Class 5").build();
        Student s1 = Student.builder().id(101L).name("Aarav").school(school).active(true).build();
        Student s2 = Student.builder().id(102L).name("Riya").school(school).active(true).build();
        StudentClass sc1 = StudentClass.builder().id(1L).student(s1).schoolClass(schoolClass).rollNumber("1").active(true).build();
        StudentClass sc2 = StudentClass.builder().id(2L).student(s2).schoolClass(schoolClass).rollNumber("2").active(true).build();

        LocalDate date = LocalDate.of(2026, 4, 15);
        Attendance existing = Attendance.builder()
                .id(500L)
                .studentClass(sc1)
                .attendanceDate(date)
                .status(AttendanceStatus.PRESENT)
                .build();

        when(schoolClassRepository.findById(10L)).thenReturn(Optional.of(schoolClass));
        when(studentClassRepository.findById(1L)).thenReturn(Optional.of(sc1));
        when(studentClassRepository.findById(2L)).thenReturn(Optional.of(sc2));
        when(attendanceRepository.findByStudentClassIdAndAttendanceDate(1L, date)).thenReturn(Optional.of(existing));
        when(attendanceRepository.findByStudentClassIdAndAttendanceDate(2L, date)).thenReturn(Optional.empty());
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> inv.getArgument(0));

        List<AttendanceReqDto> payload = List.of(
                AttendanceReqDto.builder().studentClassId(1L).status(AttendanceStatus.LATE).remarks("Bus delayed").build(),
                AttendanceReqDto.builder().studentClassId(2L).status(AttendanceStatus.PRESENT).build()
        );

        BulkAttendanceResultDto result = attendanceService.markBulkAttendance(2L, 10L, date, payload);

        assertEquals(2, result.getTotalProcessed());
        assertEquals(1, result.getUpdatedCount());
        assertEquals(1, result.getCreatedCount());
        assertEquals(AttendanceStatus.LATE, existing.getStatus());
        assertEquals("Bus delayed", existing.getRemarks());
        verify(attendanceRepository, times(2)).save(any(Attendance.class));
    }

    @Test
    void getClassAttendanceSheet_mergesActiveRosterWithExistingMarks() {
        School school = buildSchool(2L);
        SchoolClass schoolClass = SchoolClass.builder().id(10L).school(school).className("Class 5").build();
        Student s1 = Student.builder().id(101L).name("Aarav").school(school).active(true).build();
        Student s2 = Student.builder().id(102L).name("Riya").school(school).active(true).build();
        StudentClass sc1 = StudentClass.builder().id(1L).student(s1).schoolClass(schoolClass).rollNumber("1").active(true).build();
        StudentClass sc2 = StudentClass.builder().id(2L).student(s2).schoolClass(schoolClass).rollNumber("2").active(true).build();

        LocalDate date = LocalDate.of(2026, 4, 15);
        Attendance existing = Attendance.builder()
                .id(500L)
                .studentClass(sc1)
                .attendanceDate(date)
                .status(AttendanceStatus.ABSENT)
                .remarks("Fever")
                .build();

        when(schoolClassRepository.findById(10L)).thenReturn(Optional.of(schoolClass));
        when(studentClassRepository.findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(10L))
                .thenReturn(List.of(sc1, sc2));
        when(attendanceRepository.findByStudentClassSchoolClassIdAndAttendanceDate(10L, date))
                .thenReturn(List.of(existing));

        List<AttendanceSheetItemDto> sheet = attendanceService.getClassAttendanceSheet(2L, 10L, date);

        assertEquals(2, sheet.size());
        assertTrue(sheet.get(0).isMarked());
        assertEquals(AttendanceStatus.ABSENT, sheet.get(0).getStatus());
        assertEquals("Fever", sheet.get(0).getRemarks());

        assertFalse(sheet.get(1).isMarked());
        assertEquals(AttendanceStatus.PRESENT, sheet.get(1).getStatus());
        assertNull(sheet.get(1).getAttendanceId());
    }

    @Test
    void getClassWiseMonthlyStats_computesPresentLateHalfDayAndExcludesPending() {
        School school = buildSchool(2L);
        SchoolClass sc = SchoolClass.builder()
                .id(10L)
                .school(school)
                .className("Class 5")
                .section("A")
                .academicYear("2026-27")
                .active(true)
                .build();

        when(schoolRepository.existsBySchoolId(2L)).thenReturn(true);
        when(schoolClassRepository.findBySchool_SchoolIdAndActiveTrue(2L)).thenReturn(List.of(sc));
        when(studentClassRepository.countActiveStudentsInClass(10L)).thenReturn(2L);

        List<Object[]> rows = List.of(
                new Object[]{10L, AttendanceStatus.PRESENT, 5L},
                new Object[]{10L, AttendanceStatus.LATE, 2L},
                new Object[]{10L, AttendanceStatus.HALF_DAY, 1L},
                new Object[]{10L, AttendanceStatus.ABSENT, 1L},
                new Object[]{10L, AttendanceStatus.LEAVE, 1L},
                new Object[]{10L, AttendanceStatus.PENDING, 3L}
        );
        when(attendanceRepository.getClassWiseAttendanceSummaryBySchoolAndDateRange(
                eq(2L), eq(LocalDate.of(2026, 4, 1)), eq(LocalDate.of(2026, 4, 30))))
                .thenReturn(rows);

        List<ClassAttendanceStatsDto> stats = attendanceService.getClassWiseMonthlyStats(2L, 4, 2026);

        assertEquals(1, stats.size());
        ClassAttendanceStatsDto dto = stats.get(0);
        // Effective present = 5 + 2 + 1 = 8; total excluding PENDING = 8 + 1 + 1 = 10 -> 80.0%
        assertEquals(8L, dto.getPresentCount());
        assertEquals(10L, dto.getTotalRecords());
        assertEquals(80.0, dto.getAttendancePercentage());
        assertEquals(2L, dto.getTotalStudents());
    }

    @Test
    void getStudentWiseMonthlyStats_aggregatesPerStudentPercentages() {
        School school = buildSchool(2L);
        SchoolClass schoolClass = SchoolClass.builder().id(10L).school(school).className("Class 5").build();
        Student s1 = Student.builder().id(101L).name("Aarav").school(school).active(true).build();
        StudentClass sc1 = StudentClass.builder().id(1L).student(s1).schoolClass(schoolClass).rollNumber("1").active(true).build();

        when(schoolClassRepository.findById(10L)).thenReturn(Optional.of(schoolClass));
        when(studentClassRepository.findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(10L))
                .thenReturn(List.of(sc1));

        List<Object[]> rows = List.of(
                new Object[]{101L, AttendanceStatus.PRESENT, 3L},
                new Object[]{101L, AttendanceStatus.ABSENT, 1L}
        );
        when(attendanceRepository.getStudentWiseAttendanceSummaryByClassAndDateRange(
                eq(10L), eq(LocalDate.of(2026, 4, 1)), eq(LocalDate.of(2026, 4, 30))))
                .thenReturn(rows);

        List<StudentAttendanceStatsDto> result = attendanceService.getStudentWiseMonthlyStats(2L, 10L, 4, 2026);

        assertEquals(1, result.size());
        assertEquals(101L, result.get(0).getStudentId());
        assertEquals(3L, result.get(0).getPresentCount());
        assertEquals(1L, result.get(0).getAbsentCount());
        assertEquals(75.0, result.get(0).getAttendancePercentage());
    }
}
