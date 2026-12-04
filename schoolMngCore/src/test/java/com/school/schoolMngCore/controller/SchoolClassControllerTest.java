package com.school.schoolMngCore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.schoolMngCore.dto.SchoolClassReqDto;
import com.school.schoolMngCore.dto.SchoolClassRespDto;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.SchoolClassService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SchoolClassController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class SchoolClassControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SchoolClassService schoolClassService;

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
    void classManagementEndpoints_forbidTeacherRole() throws Exception {
        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");

        SchoolClassReqDto req = SchoolClassReqDto.builder()
                .schoolId(2L)
                .className("10")
                .section("A")
                .academicYear("2025-2026")
                .build();

        mockMvc.perform(get("/api/schools/2/classes")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/schools/2/classes")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/schools/2/classes/5")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/schools/2/classes/5/deactivate")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/schools/2/classes/5/activate")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/schools/2/classes/5")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void classManagementEndpoints_allowAdminRole() throws Exception {
        mockAuthenticatedUser("admin1", "ROLE_ADMIN");

        SchoolClassReqDto req = SchoolClassReqDto.builder()
                .schoolId(2L)
                .className("10")
                .section("A")
                .academicYear("2025-2026")
                .build();

        SchoolClassRespDto resp = SchoolClassRespDto.builder()
                .id(5L)
                .schoolId(2L)
                .className("10")
                .section("A")
                .academicYear("2025-2026")
                .active(true)
                .build();

        when(schoolClassService.createClass(eq(2L), any(SchoolClassReqDto.class))).thenReturn(resp);
        when(schoolClassService.getAllClassesBySchool(eq(2L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(resp)));

        mockMvc.perform(post("/api/schools/2/classes")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(5));

        mockMvc.perform(get("/api/schools/2/classes")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].className").value("10"));
    }
}
