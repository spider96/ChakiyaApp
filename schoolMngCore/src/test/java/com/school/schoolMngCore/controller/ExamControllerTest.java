package com.school.schoolMngCore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.schoolMngCore.dto.*;
import com.school.schoolMngCore.enums.ExamAttendanceStatus;
import com.school.schoolMngCore.enums.ExamStatus;
import com.school.schoolMngCore.enums.ExamType;
import com.school.schoolMngCore.enums.MarksEntryStatus;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.ExamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ExamController.class, ResultsPortalController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class ExamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ExamService examService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private void mockUser(String username, String role) {
        UserDetails userDetails = new User(username, "pw", List.of(new SimpleGrantedAuthority(role)));
        doNothing().when(jwtUtil).validateTokenOrThrow("tok");
        when(jwtUtil.extractUsername("tok")).thenReturn(username);
        when(customUserDetailsService.loadUserByUsername(username)).thenReturn(userDetails);
        when(jwtUtil.isTokenValid("tok", userDetails)).thenReturn(true);
    }

    @Test
    void publicResultsPortalAndSchedule_allowAnonymousGuests() throws Exception {
        when(examService.getPublishedExams(2L)).thenReturn(List.of(
                PublishedExamOptionDto.builder().examId(10L).examName("Annual Exam").build()
        ));
        when(examService.lookupPublishedResult(eq(2L), any())).thenReturn(
                StudentMarksheetRespDto.builder().studentName("Aarav").admissionNumber("ADM-1").passed(true).build()
        );
        when(examService.getExamSchedule(2L)).thenReturn(List.of());

        mockMvc.perform(get("/api/schools/2/results/published"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].examName").value("Annual Exam"));

        PortalResultLookupReqDto lookupReq = PortalResultLookupReqDto.builder()
                .examId(10L)
                .admissionNumber("ADM-1")
                .dateOfBirth(LocalDate.of(2010, 5, 10))
                .build();

        mockMvc.perform(post("/api/schools/2/results/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lookupReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentName").value("Aarav"));

        mockMvc.perform(get("/api/schools/2/exams/schedule"))
                .andExpect(status().isOk());

        // Anonymous guests must be rejected (401) from staff exam management & marks sheets
        mockMvc.perform(get("/api/schools/2/exams"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/schools/2/exams/subjects/30/marks-sheet"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void teacherCanUploadMarks_butCannotCreateExamOrPublish() throws Exception {
        mockUser("teacher1", "ROLE_TEACHER");

        ExamReqDto createReq = ExamReqDto.builder()
                .name("Mid Term")
                .examType(ExamType.MID_TERM)
                .academicYear("2026-27")
                .build();

        mockMvc.perform(post("/api/schools/2/exams")
                        .header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/schools/2/exams/classes/20/publish")
                        .header("Authorization", "Bearer tok"))
                .andExpect(status().isForbidden());

        BulkExamMarksReqDto marksReq = BulkExamMarksReqDto.builder()
                .action("SUBMIT")
                .entries(List.of(BulkExamMarksEntryDto.builder()
                        .studentClassId(1001L)
                        .attendanceStatus(ExamAttendanceStatus.PRESENT)
                        .theoryMarks(new BigDecimal("60"))
                        .practicalMarks(new BigDecimal("25"))
                        .build()))
                .build();

        when(examService.saveBulkMarks(eq(2L), eq(30L), any(), eq("teacher1"))).thenReturn(
                BulkExamMarksSaveRespDto.builder()
                        .totalProcessed(1)
                        .marksStatus(MarksEntryStatus.SUBMITTED)
                        .enteredCount(1)
                        .totalStudents(1)
                        .build()
        );

        mockMvc.perform(post("/api/schools/2/exams/subjects/30/marks/bulk")
                        .header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(marksReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.marksStatus").value("SUBMITTED"));
    }

    @Test
    void adminCanCreateExamAndPublish() throws Exception {
        mockUser("admin1", "ROLE_ADMIN");

        ExamReqDto createReq = ExamReqDto.builder()
                .name("Final Exam")
                .examType(ExamType.FINAL)
                .academicYear("2026-27")
                .build();

        when(examService.createExam(eq(2L), any())).thenReturn(
                ExamRespDto.builder().id(10L).schoolId(2L).name("Final Exam").status(ExamStatus.DRAFT).build()
        );

        mockMvc.perform(post("/api/schools/2/exams")
                        .header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(10));
    }
}
