package com.school.schoolMngCore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.schoolMngCore.dto.StudentReqDto;
import com.school.schoolMngCore.dto.StudentRespDto;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.StudentService;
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

@WebMvcTest(StudentController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private StudentService studentService;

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
    void createStudent_allowsTeacherAndReturns201() throws Exception {
        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");

        StudentReqDto req = StudentReqDto.builder()
                .name("Riya")
                .schoolId(2L)
                .admissionNumber("ADM-201")
                .dateOfAdmission(LocalDate.of(2026, 4, 1))
                .build();

        StudentRespDto resp = StudentRespDto.builder()
                .id(12L)
                .schoolId(2L)
                .name("Riya")
                .admissionNumber("ADM-201")
                .active(true)
                .build();

        when(studentService.createStudent(eq(2L), any(StudentReqDto.class))).thenReturn(resp);

        mockMvc.perform(post("/api/students/2")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(12));
    }

    @Test
    void getAllStudents_passesStatusFilter() throws Exception {
        mockAuthenticatedUser("admin1", "ROLE_ADMIN");

        StudentRespDto archived = StudentRespDto.builder()
                .id(15L)
                .schoolId(2L)
                .name("Old Student")
                .active(false)
                .build();
        when(studentService.getAllStudentsBySchool(2L, "INACTIVE")).thenReturn(List.of(archived));

        mockMvc.perform(get("/api/students/2")
                        .param("status", "INACTIVE")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(15))
                .andExpect(jsonPath("$.data[0].active").value(false));
    }

    @Test
    void softDeleteStudent_allowsTeacherWithActorName() throws Exception {
        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");
        doNothing().when(studentService).softDeleteStudent(2L, 12L, "teacher1");

        mockMvc.perform(delete("/api/students/2/12")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(studentService).softDeleteStudent(2L, 12L, "teacher1");
    }

    @Test
    void restoreStudent_forbidsTeacherAndAllowsAdmin() throws Exception {
        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");

        mockMvc.perform(patch("/api/students/2/12/restore")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockAuthenticatedUser("admin1", "ROLE_ADMIN");
        StudentRespDto restored = StudentRespDto.builder().id(12L).schoolId(2L).name("Riya").active(true).build();
        when(studentService.restoreStudent(2L, 12L)).thenReturn(restored);

        mockMvc.perform(patch("/api/students/2/12/restore")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void hardDeleteStudent_forbidsTeacherAndAllowsAdmin() throws Exception {
        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");

        mockMvc.perform(delete("/api/students/2/12/permanent")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockAuthenticatedUser("admin1", "ROLE_ADMIN");
        doNothing().when(studentService).hardDeleteStudent(2L, 12L);

        mockMvc.perform(delete("/api/students/2/12/permanent")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(studentService).hardDeleteStudent(2L, 12L);
    }
}
