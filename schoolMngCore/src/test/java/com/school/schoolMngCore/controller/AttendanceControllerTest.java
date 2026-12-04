package com.school.schoolMngCore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.schoolMngCore.dto.*;
import com.school.schoolMngCore.enums.AttendanceStatus;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.AttendanceService;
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

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AttendanceController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class AttendanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AttendanceService attendanceService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private void mockAuthenticatedUser(String username, String role) {
        UserDetails userDetails = new User(
                username,
                "password",
                List.of(new SimpleGrantedAuthority(role))
        );
        doNothing().when(jwtUtil).validateTokenOrThrow("test-token");
        when(jwtUtil.extractUsername("test-token")).thenReturn(username);
        when(customUserDetailsService.loadUserByUsername(username)).thenReturn(userDetails);
        when(jwtUtil.isTokenValid("test-token", userDetails)).thenReturn(true);
    }

    @Test
    void markBulkAttendance_allowsTeacherAndReturnsCounts() throws Exception {
        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");

        BulkAttendanceResultDto result = BulkAttendanceResultDto.builder()
                .totalProcessed(2)
                .createdCount(1)
                .updatedCount(1)
                .build();

        when(attendanceService.markBulkAttendance(eq(2L), eq(10L), eq(LocalDate.of(2026, 4, 15)), any()))
                .thenReturn(result);

        List<AttendanceReqDto> payload = List.of(
                AttendanceReqDto.builder().studentClassId(1L).status(AttendanceStatus.PRESENT).build()
        );

        mockMvc.perform(post("/api/schools/2/attendance/class/10/bulk")
                        .param("date", "2026-04-15")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalProcessed").value(2))
                .andExpect(jsonPath("$.data.createdCount").value(1))
                .andExpect(jsonPath("$.data.updatedCount").value(1));
    }

    @Test
    void getClassAttendanceSheet_forbidsStudentAndAllowsTeacher() throws Exception {
        mockAuthenticatedUser("student1", "ROLE_STUDENT");

        mockMvc.perform(get("/api/schools/2/attendance/class/10/sheet")
                        .param("date", "2026-04-15")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");
        AttendanceSheetItemDto item = AttendanceSheetItemDto.builder()
                .studentClassId(1L)
                .studentId(101L)
                .studentName("Aarav")
                .rollNumber("1")
                .status(AttendanceStatus.PRESENT)
                .marked(false)
                .build();
        when(attendanceService.getClassAttendanceSheet(2L, 10L, LocalDate.of(2026, 4, 15)))
                .thenReturn(List.of(item));

        mockMvc.perform(get("/api/schools/2/attendance/class/10/sheet")
                        .param("date", "2026-04-15")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].studentName").value("Aarav"))
                .andExpect(jsonPath("$.data[0].marked").value(false));
    }

    @Test
    void getStudentAttendance_allowsStudentRole() throws Exception {
        mockAuthenticatedUser("student1", "ROLE_STUDENT");
        AttendanceDto dto = AttendanceDto.builder()
                .id(5L)
                .studentId(101L)
                .studentName("Aarav")
                .status(AttendanceStatus.PRESENT)
                .attendanceDate(LocalDate.of(2026, 4, 15))
                .build();
        when(attendanceService.getAttendanceByStudent(2L, 101L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/schools/2/attendance/student/101")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].studentName").value("Aarav"));
    }

    @Test
    void getClassAndStudentStats_returnsStats() throws Exception {
        mockAuthenticatedUser("admin1", "ROLE_ADMIN");

        ClassAttendanceStatsDto classStat = ClassAttendanceStatsDto.builder()
                .schoolClassId(10L)
                .className("Class 5")
                .attendancePercentage(85.0)
                .build();
        when(attendanceService.getClassWiseMonthlyStats(2L, 4, 2026)).thenReturn(List.of(classStat));

        mockMvc.perform(get("/api/schools/2/attendance/stats/classes")
                        .param("month", "4")
                        .param("year", "2026")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].attendancePercentage").value(85.0));

        StudentAttendanceStatsDto studentStat = StudentAttendanceStatsDto.builder()
                .studentId(101L)
                .studentName("Aarav")
                .attendancePercentage(90.0)
                .build();
        when(attendanceService.getStudentWiseMonthlyStats(2L, 10L, 4, 2026)).thenReturn(List.of(studentStat));

        mockMvc.perform(get("/api/schools/2/attendance/class/10/students/monthly")
                        .param("month", "4")
                        .param("year", "2026")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].studentName").value("Aarav"));
    }

    @Test
    void deleteAttendance_forbidsTeacherAndAllowsAdmin() throws Exception {
        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");

        mockMvc.perform(delete("/api/schools/2/attendance/500")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockAuthenticatedUser("admin1", "ROLE_ADMIN");
        doNothing().when(attendanceService).deleteAttendance(2L, 500L);

        mockMvc.perform(delete("/api/schools/2/attendance/500")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(attendanceService).deleteAttendance(2L, 500L);
    }
}
