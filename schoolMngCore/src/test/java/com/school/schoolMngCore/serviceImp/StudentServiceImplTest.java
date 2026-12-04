package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.StudentClassReqDto;
import com.school.schoolMngCore.dto.StudentClassRespDto;
import com.school.schoolMngCore.dto.StudentReqDto;
import com.school.schoolMngCore.dto.StudentRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.Student;
import com.school.schoolMngCore.entity.StudentClass;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.mapper.StudentMapper;
import com.school.schoolMngCore.repository.AttendanceRepository;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.repository.StudentClassRepository;
import com.school.schoolMngCore.repository.StudentRepository;
import com.school.schoolMngCore.service.StudentClassService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InOrder;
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
class StudentServiceImplTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private SchoolRepository schoolRepository;

    @Mock
    private StudentClassRepository studentClassRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private StudentClassService studentClassService;

    private StudentMapper studentMapper;
    private StudentServiceImpl studentService;

    @BeforeEach
    void setUp() {
        studentMapper = Mappers.getMapper(StudentMapper.class);
        studentService = new StudentServiceImpl(
                studentRepository,
                schoolRepository,
                studentClassRepository,
                attendanceRepository,
                studentMapper,
                studentClassService
        );
    }

    @Test
    void createStudent_createsStudentAndAutoEnrollsInClass() {
        School school = new School();
        school.setSchoolId(2L);
        school.setSchoolName("UHS Chakiya");

        StudentReqDto req = StudentReqDto.builder()
                .name("Aarav Kumar")
                .schoolId(2L)
                .admissionNumber("ADM-101")
                .dateOfAdmission(LocalDate.of(2026, 4, 1))
                .schoolClassId(10L)
                .rollNumber("1")
                .aadhar(false)
                .build();

        when(schoolRepository.findBySchoolId(2L)).thenReturn(Optional.of(school));
        when(studentRepository.existsByAdmissionNumberAndSchoolSchoolId("ADM-101", 2L)).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> {
            Student s = inv.getArgument(0);
            s.setId(55L);
            return s;
        });

        StudentClassRespDto classResp = StudentClassRespDto.builder()
                .id(99L)
                .schoolClassId(10L)
                .className("Class 5")
                .section("A")
                .academicYear("2026-27")
                .rollNumber("1")
                .build();
        when(studentClassService.assignStudentToClass(eq(2L), any(StudentClassReqDto.class))).thenReturn(classResp);

        StudentRespDto result = studentService.createStudent(2L, req);

        assertEquals(55L, result.getId());
        assertEquals(10L, result.getSchoolClassId());
        assertEquals(99L, result.getStudentClassId());
        assertEquals("Class 5", result.getClassName());
        assertEquals("1", result.getRollNumber());
        assertTrue(result.isActive());
    }

    @Test
    void createStudent_throwsWhenSchoolIdMismatchesPath() {
        StudentReqDto req = StudentReqDto.builder()
                .name("Aarav")
                .schoolId(99L)
                .admissionNumber("ADM-1")
                .dateOfAdmission(LocalDate.of(2026, 4, 1))
                .build();

        assertThrows(BadRequestException.class, () -> studentService.createStudent(2L, req));
        verifyNoInteractions(studentRepository);
    }

    @Test
    void getAllStudentsBySchool_filtersByActiveInactiveAndAll() {
        School school = new School();
        school.setSchoolId(2L);

        Student activeStudent = Student.builder().id(1L).name("Active").school(school).active(true).build();
        Student archivedStudent = Student.builder().id(2L).name("Archived").school(school).active(false).build();

        when(schoolRepository.existsBySchoolId(2L)).thenReturn(true);
        when(studentRepository.findBySchoolSchoolIdAndActiveIsTrue(2L)).thenReturn(List.of(activeStudent));
        when(studentRepository.findBySchoolSchoolIdAndActive(2L, false)).thenReturn(List.of(archivedStudent));
        when(studentRepository.findBySchoolSchoolId(2L)).thenReturn(List.of(activeStudent, archivedStudent));
        when(studentClassService.getCurrentEnrollment(any())).thenThrow(new ResourceNotFoundException("No enrollment"));

        List<StudentRespDto> activeList = studentService.getAllStudentsBySchool(2L, "ACTIVE");
        List<StudentRespDto> inactiveList = studentService.getAllStudentsBySchool(2L, "INACTIVE");
        List<StudentRespDto> allList = studentService.getAllStudentsBySchool(2L, "ALL");

        assertEquals(1, activeList.size());
        assertEquals("Active", activeList.get(0).getName());
        assertEquals(1, inactiveList.size());
        assertEquals("Archived", inactiveList.get(0).getName());
        assertEquals(2, allList.size());
    }

    @Test
    void softDeleteStudent_marksInactiveRecordsAuditAndDeactivatesEnrollments() {
        School school = new School();
        school.setSchoolId(2L);

        Student student = Student.builder().id(55L).name("Aarav").school(school).active(true).build();
        StudentClass enrollment = StudentClass.builder().id(99L).student(student).active(true).build();

        when(studentRepository.findById(55L)).thenReturn(Optional.of(student));
        when(studentClassRepository.findAllByStudentIdAndActiveIsTrue(55L)).thenReturn(List.of(enrollment));

        studentService.softDeleteStudent(2L, 55L, "admin1");

        assertFalse(student.isActive());
        assertEquals("admin1", student.getDeletedBy());
        assertNotNull(student.getDeletedAt());
        assertFalse(enrollment.isActive());
        verify(studentRepository).save(student);
        verify(studentClassRepository).save(enrollment);
        verifyNoInteractions(attendanceRepository);
    }

    @Test
    void restoreStudent_clearsSoftDeleteAuditAndSetsActiveTrue() {
        School school = new School();
        school.setSchoolId(2L);

        Student student = Student.builder()
                .id(55L)
                .name("Aarav")
                .school(school)
                .active(false)
                .deletedBy("admin1")
                .build();

        when(studentRepository.findById(55L)).thenReturn(Optional.of(student));
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));
        when(studentClassService.getCurrentEnrollment(55L)).thenThrow(new ResourceNotFoundException("None"));

        StudentRespDto restored = studentService.restoreStudent(2L, 55L);

        assertTrue(restored.isActive());
        assertNull(restored.getDeletedAt());
        assertNull(restored.getDeletedBy());
    }

    @Test
    void hardDeleteStudent_cascadesAttendanceThenEnrollmentsThenStudent() {
        School school = new School();
        school.setSchoolId(2L);

        Student student = Student.builder().id(55L).name("Aarav").school(school).active(false).build();
        when(studentRepository.findById(55L)).thenReturn(Optional.of(student));

        studentService.hardDeleteStudent(2L, 55L);

        InOrder inOrder = inOrder(attendanceRepository, studentClassRepository, studentRepository);
        inOrder.verify(attendanceRepository).deleteByStudentClassStudentId(55L);
        inOrder.verify(studentClassRepository).deleteByStudentId(55L);
        inOrder.verify(studentRepository).delete(student);
    }

    @Test
    void softDeleteStudent_throwsWhenStudentBelongsToDifferentSchool() {
        School otherSchool = new School();
        otherSchool.setSchoolId(9L);

        Student student = Student.builder().id(55L).name("Aarav").school(otherSchool).active(true).build();
        when(studentRepository.findById(55L)).thenReturn(Optional.of(student));

        assertThrows(BadRequestException.class, () -> studentService.softDeleteStudent(2L, 55L, "admin"));
    }
}
