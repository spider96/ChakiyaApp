package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.*;
import com.school.schoolMngCore.entity.*;
import com.school.schoolMngCore.enums.*;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.repository.*;
import com.school.schoolMngCore.util.ExamResultCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExamServiceImplTest {

    @Mock private ExamRepository examRepository;
    @Mock private ExamClassRepository examClassRepository;
    @Mock private ExamSubjectRepository examSubjectRepository;
    @Mock private StudentExamMarkRepository studentExamMarkRepository;
    @Mock private StudentExamResultRepository studentExamResultRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private SchoolRepository schoolRepository;
    @Mock private SchoolClassRepository schoolClassRepository;
    @Mock private StudentClassRepository studentClassRepository;

    private ExamServiceImpl examService;

    @BeforeEach
    void setUp() {
        examService = new ExamServiceImpl(
                examRepository,
                examClassRepository,
                examSubjectRepository,
                studentExamMarkRepository,
                studentExamResultRepository,
                subjectRepository,
                schoolRepository,
                schoolClassRepository,
                studentClassRepository,
                new ExamResultCalculator()
        );
    }

    @Test
    void assignClasses_transitionsExamFromDraftToScheduled() {
        School school = School.builder().schoolId(2L).schoolName("UHS Chakiya").build();
        Exam exam = Exam.builder().id(10L).school(school).name("Mid-Term").status(ExamStatus.DRAFT).build();
        SchoolClass cls = SchoolClass.builder().id(5L).school(school).className("10").section("A").academicYear("2026-27").build();

        when(examRepository.findByIdAndSchoolSchoolId(10L, 2L)).thenReturn(Optional.of(exam));
        when(schoolClassRepository.findById(5L)).thenReturn(Optional.of(cls));
        when(examClassRepository.existsByExamIdAndSchoolClassId(10L, 5L)).thenReturn(false);
        when(examClassRepository.findByExamIdOrderBySchoolClassClassNameAscSchoolClassSectionAsc(10L)).thenReturn(List.of());

        ExamRespDto resp = examService.assignClasses(2L, 10L, ExamClassAssignReqDto.builder().classIds(List.of(5L)).build());

        assertEquals(ExamStatus.SCHEDULED, resp.getStatus());
        verify(examClassRepository).save(any(ExamClass.class));
        verify(examRepository).save(exam);
    }

    @Test
    void saveBulkMarks_validatesTheoryAndPracticalAndHandlesSubmit() {
        School school = School.builder().schoolId(2L).build();
        Exam exam = Exam.builder().id(10L).school(school).name("Final").build();
        SchoolClass sc = SchoolClass.builder().id(5L).school(school).className("12").section("A").academicYear("2026-27").build();
        ExamClass ec = ExamClass.builder().id(20L).exam(exam).schoolClass(sc).status(ExamClassStatus.OPEN).build();
        Subject physics = Subject.builder().id(3L).school(school).name("Physics").code("PHY").active(true).build();
        ExamSubject examSubject = ExamSubject.builder()
                .id(30L)
                .examClass(ec)
                .subject(physics)
                .subjectName("Physics")
                .theoryMaxMarks(new BigDecimal("70.00"))
                .practicalMaxMarks(new BigDecimal("30.00"))
                .maxMarks(new BigDecimal("100.00"))
                .passingMarks(new BigDecimal("33.00"))
                .marksStatus(MarksEntryStatus.PENDING)
                .build();

        Student s1 = Student.builder().id(101L).name("Aarav").build();
        Student s2 = Student.builder().id(102L).name("Priya").build();
        StudentClass e1 = StudentClass.builder().id(1001L).student(s1).schoolClass(sc).rollNumber("1").active(true).build();
        StudentClass e2 = StudentClass.builder().id(1002L).student(s2).schoolClass(sc).rollNumber("2").active(true).build();

        when(examSubjectRepository.findByIdAndExamClassExamSchoolSchoolId(30L, 2L)).thenReturn(Optional.of(examSubject));
        when(studentClassRepository.findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(5L)).thenReturn(List.of(e1, e2));
        when(studentExamMarkRepository.findByExamSubjectId(30L)).thenReturn(List.of());

        // Out-of-range practical marks (>30) must fail
        BulkExamMarksReqDto invalidReq = BulkExamMarksReqDto.builder()
                .action("DRAFT")
                .entries(List.of(
                        BulkExamMarksEntryDto.builder()
                                .studentClassId(1001L)
                                .attendanceStatus(ExamAttendanceStatus.PRESENT)
                                .theoryMarks(new BigDecimal("55"))
                                .practicalMarks(new BigDecimal("35"))
                                .build()
                ))
                .build();

        assertThrows(BadRequestException.class,
                () -> examService.saveBulkMarks(2L, 30L, invalidReq, "teacher1"));

        // Valid SUBMIT with 1 PRESENT + 1 ABSENT
        BulkExamMarksReqDto validSubmit = BulkExamMarksReqDto.builder()
                .action("SUBMIT")
                .entries(List.of(
                        BulkExamMarksEntryDto.builder()
                                .studentClassId(1001L)
                                .attendanceStatus(ExamAttendanceStatus.PRESENT)
                                .theoryMarks(new BigDecimal("55"))
                                .practicalMarks(new BigDecimal("25"))
                                .build(),
                        BulkExamMarksEntryDto.builder()
                                .studentClassId(1002L)
                                .attendanceStatus(ExamAttendanceStatus.ABSENT)
                                .build()
                ))
                .build();

        BulkExamMarksSaveRespDto resp = examService.saveBulkMarks(2L, 30L, validSubmit, "teacher1");

        assertEquals(2, resp.getTotalProcessed());
        assertEquals(MarksEntryStatus.SUBMITTED, resp.getMarksStatus());
        assertEquals(2, resp.getEnteredCount());
    }

    @Test
    void publishExamClass_computesTotalsDivisionsRanksAndLocksSubjects() {
        School school = School.builder().schoolId(2L).schoolName("UHS Chakiya").build();
        Exam exam = Exam.builder().id(10L).school(school).name("Annual Exam").examType(ExamType.FINAL).academicYear("2026-27").status(ExamStatus.SCHEDULED).build();
        SchoolClass sc = SchoolClass.builder().id(5L).school(school).className("10").section("A").academicYear("2026-27").build();
        ExamClass ec = ExamClass.builder().id(20L).exam(exam).schoolClass(sc).status(ExamClassStatus.OPEN).build();

        Subject math = Subject.builder().id(1L).school(school).name("Math").code("MTH").build();
        Subject phy = Subject.builder().id(2L).school(school).name("Physics").code("PHY").build();

        ExamSubject subMath = ExamSubject.builder()
                .id(31L).examClass(ec).subject(math).subjectName("Math").subjectCode("MTH")
                .theoryMaxMarks(new BigDecimal("100.00")).practicalMaxMarks(BigDecimal.ZERO)
                .maxMarks(new BigDecimal("100.00")).passingMarks(new BigDecimal("33.00"))
                .marksStatus(MarksEntryStatus.SUBMITTED).build();

        ExamSubject subPhy = ExamSubject.builder()
                .id(32L).examClass(ec).subject(phy).subjectName("Physics").subjectCode("PHY")
                .theoryMaxMarks(new BigDecimal("70.00")).practicalMaxMarks(new BigDecimal("30.00"))
                .maxMarks(new BigDecimal("100.00")).passingMarks(new BigDecimal("33.00"))
                .marksStatus(MarksEntryStatus.SUBMITTED).build();

        Student s1 = Student.builder().id(101L).name("Aarav").admissionNumber("ADM-1").dateOfBirth(LocalDate.of(2010, 5, 10)).build();
        Student s2 = Student.builder().id(102L).name("Riya").admissionNumber("ADM-2").dateOfBirth(LocalDate.of(2010, 8, 12)).build();
        StudentClass e1 = StudentClass.builder().id(1001L).student(s1).schoolClass(sc).rollNumber("1").active(true).build();
        StudentClass e2 = StudentClass.builder().id(1002L).student(s2).schoolClass(sc).rollNumber("2").active(true).build();

        StudentExamMark m1Math = StudentExamMark.builder().examSubject(subMath).studentClass(e1).attendanceStatus(ExamAttendanceStatus.PRESENT)
                .theoryMarks(new BigDecimal("85")).practicalMarks(BigDecimal.ZERO).totalMarks(new BigDecimal("85")).build();
        StudentExamMark m1Phy = StudentExamMark.builder().examSubject(subPhy).studentClass(e1).attendanceStatus(ExamAttendanceStatus.PRESENT)
                .theoryMarks(new BigDecimal("55")).practicalMarks(new BigDecimal("25")).totalMarks(new BigDecimal("80")).build();

        StudentExamMark m2Math = StudentExamMark.builder().examSubject(subMath).studentClass(e2).attendanceStatus(ExamAttendanceStatus.PRESENT)
                .theoryMarks(new BigDecimal("20")).practicalMarks(BigDecimal.ZERO).totalMarks(new BigDecimal("20")).build();
        StudentExamMark m2Phy = StudentExamMark.builder().examSubject(subPhy).studentClass(e2).attendanceStatus(ExamAttendanceStatus.PRESENT)
                .theoryMarks(new BigDecimal("45")).practicalMarks(new BigDecimal("25")).totalMarks(new BigDecimal("70")).build();

        when(examClassRepository.findByIdAndExamSchoolSchoolId(20L, 2L)).thenReturn(Optional.of(ec));
        when(studentClassRepository.countActiveStudentsInClass(5L)).thenReturn(2L);
        when(examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(20L)).thenReturn(List.of(subMath, subPhy));
        when(studentExamMarkRepository.countByExamSubjectId(31L)).thenReturn(2L);
        when(studentExamMarkRepository.countByExamSubjectId(32L)).thenReturn(2L);
        when(studentClassRepository.findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(5L)).thenReturn(List.of(e1, e2));
        when(studentExamMarkRepository.findByExamSubjectExamClassId(20L)).thenReturn(List.of(m1Math, m1Phy, m2Math, m2Phy));

        ClassResultSummaryRespDto summary = examService.publishExamClass(2L, 20L, "admin1");

        assertEquals(ExamClassStatus.PUBLISHED, summary.getStatus());
        assertEquals(MarksEntryStatus.LOCKED, subMath.getMarksStatus());
        assertEquals(MarksEntryStatus.LOCKED, subPhy.getMarksStatus());
        assertEquals(1, summary.getPassedStudents());
        assertEquals(1, summary.getFailedStudents());

        StudentMarksheetRespDto topper = summary.getResults().get(0);
        assertEquals("Aarav", topper.getStudentName());
        assertEquals(1, topper.getRankInClass());
        assertEquals("1st Division", topper.getDivision());
        assertTrue(topper.isPassed());
        assertEquals(new BigDecimal("165.00"), topper.getTotalObtainedMarks());

        StudentMarksheetRespDto second = summary.getResults().get(1);
        assertFalse(second.isPassed());
        assertNull(second.getRankInClass());
        assertEquals("Fail", second.getDivision());
    }

    @Test
    void lookupPublishedResult_returnsMarksheetWithTheoryAndPracticalBreakdown() {
        when(schoolRepository.existsBySchoolId(2L)).thenReturn(true);

        School school = School.builder().schoolId(2L).schoolName("UHS Chakiya").build();
        Exam exam = Exam.builder().id(10L).school(school).name("Annual").examType(ExamType.FINAL).academicYear("2026-27").build();
        SchoolClass sc = SchoolClass.builder().id(5L).school(school).className("10").section("A").build();
        ExamClass ec = ExamClass.builder().id(20L).exam(exam).schoolClass(sc).status(ExamClassStatus.PUBLISHED).build();
        Student st = Student.builder().id(101L).name("Aarav").admissionNumber("ADM-1").dateOfBirth(LocalDate.of(2010, 5, 10)).build();
        StudentClass stc = StudentClass.builder().id(1001L).student(st).schoolClass(sc).rollNumber("1").build();

        Subject phy = Subject.builder().id(2L).school(school).name("Physics").code("PHY").build();
        ExamSubject subPhy = ExamSubject.builder()
                .id(32L).examClass(ec).subject(phy).subjectName("Physics").subjectCode("PHY")
                .theoryMaxMarks(new BigDecimal("70.00")).practicalMaxMarks(new BigDecimal("30.00"))
                .maxMarks(new BigDecimal("100.00")).passingMarks(new BigDecimal("33.00")).build();
        StudentExamMark mark = StudentExamMark.builder()
                .examSubject(subPhy).studentClass(stc).attendanceStatus(ExamAttendanceStatus.PRESENT)
                .theoryMarks(new BigDecimal("55.00")).practicalMarks(new BigDecimal("25.00")).totalMarks(new BigDecimal("80.00")).build();

        StudentExamResult res = StudentExamResult.builder()
                .examClass(ec).studentClass(stc)
                .totalMaxMarks(new BigDecimal("100.00")).totalObtainedMarks(new BigDecimal("80.00"))
                .percentage(new BigDecimal("80.00")).grade("A").division("1st Division")
                .passed(true).failedSubjectCount(0).rankInClass(1).build();

        when(studentExamResultRepository.findPublishedResultByExamAndAdmissionNumberAndDob(
                2L, 10L, "ADM-1", LocalDate.of(2010, 5, 10))).thenReturn(Optional.of(res));
        when(examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(20L)).thenReturn(List.of(subPhy));
        when(studentExamMarkRepository.findByExamSubjectExamClassId(20L)).thenReturn(List.of(mark));

        StudentMarksheetRespDto dto = examService.lookupPublishedResult(2L, PortalResultLookupReqDto.builder()
                .examId(10L)
                .admissionNumber(" ADM-1 ")
                .dateOfBirth(LocalDate.of(2010, 5, 10))
                .build());

        assertEquals("Aarav", dto.getStudentName());
        assertEquals(new BigDecimal("55.00"), dto.getSubjects().get(0).getTheoryMarks());
        assertEquals(new BigDecimal("25.00"), dto.getSubjects().get(0).getPracticalMarks());
        assertEquals("1st Division", dto.getDivision());
    }
}
