package com.school.schoolMngCore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.schoolMngCore.dto.NoticeReqDto;
import com.school.schoolMngCore.dto.NoticeRespDto;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.NoticeService;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(NoticeController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class NoticeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private NoticeService noticeService;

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
    void getActiveNotices_allowsAnonymousGuest() throws Exception {
        NoticeRespDto dto = NoticeRespDto.builder()
                .id(1L)
                .schoolId(2L)
                .title("PTM")
                .shortDescription("Parent meeting")
                .description("Parent teacher meeting at 10 AM")
                .createdAt(LocalDateTime.now())
                .build();

        when(noticeService.getActiveNotices(2L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/schools/2/notices/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].schoolId").value(2))
                .andExpect(jsonPath("$.data[0].title").value("PTM"));
    }

    @Test
    void getNoticeById_allowsAnonymousGuest() throws Exception {
        NoticeRespDto dto = NoticeRespDto.builder()
                .id(7L)
                .schoolId(2L)
                .title("Holiday")
                .description("Closed tomorrow")
                .build();

        when(noticeService.getNoticeById(2L, 7L)).thenReturn(dto);

        mockMvc.perform(get("/api/schools/2/notices/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.data.title").value("Holiday"));
    }

    @Test
    void getAllNotices_requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/schools/2/notices"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createNotice_forbiddenForTeacherAndStudent() throws Exception {
        NoticeReqDto req = NoticeReqDto.builder()
                .schoolId(2L)
                .title("Test")
                .description("Details")
                .build();

        mockAuthenticatedUser("student1", "ROLE_STUDENT");
        mockMvc.perform(post("/api/schools/2/notices")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");
        mockMvc.perform(get("/api/schools/2/notices")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/schools/2/notices")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/schools/2/notices/12")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/schools/2/notices/12")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void createNotice_succeedsForAdmin() throws Exception {
        mockAuthenticatedUser("admin1", "ROLE_ADMIN");

        NoticeReqDto req = NoticeReqDto.builder()
                .schoolId(2L)
                .title("Exam Schedule")
                .shortDescription("Term 2 exams")
                .description("Term 2 exams start Monday")
                .validTill(LocalDate.now().plusDays(10))
                .build();

        NoticeRespDto resp = NoticeRespDto.builder()
                .id(12L)
                .schoolId(2L)
                .title("Exam Schedule")
                .shortDescription("Term 2 exams")
                .description("Term 2 exams start Monday")
                .build();

        when(noticeService.publishNotice(eq(2L), any(NoticeReqDto.class))).thenReturn(resp);

        mockMvc.perform(post("/api/schools/2/notices")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(12))
                .andExpect(jsonPath("$.data.schoolId").value(2));
    }

    @Test
    void createNotice_returnsBadRequestWhenTitleBlank() throws Exception {
        mockAuthenticatedUser("admin1", "ROLE_ADMIN");

        NoticeReqDto req = NoticeReqDto.builder()
                .schoolId(2L)
                .title("")
                .description("Details")
                .build();

        mockMvc.perform(post("/api/schools/2/notices")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void updateAndDeleteNotice_succeedForAdmin() throws Exception {
        mockAuthenticatedUser("admin1", "ROLE_ADMIN");

        NoticeReqDto req = NoticeReqDto.builder()
                .schoolId(2L)
                .title("Updated")
                .description("Updated description")
                .build();

        NoticeRespDto resp = NoticeRespDto.builder()
                .id(12L)
                .schoolId(2L)
                .title("Updated")
                .description("Updated description")
                .build();

        when(noticeService.updateNotice(eq(2L), eq(12L), any(NoticeReqDto.class))).thenReturn(resp);
        doNothing().when(noticeService).deleteNotice(2L, 12L);

        mockMvc.perform(put("/api/schools/2/notices/12")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Updated"));

        mockMvc.perform(delete("/api/schools/2/notices/12")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
