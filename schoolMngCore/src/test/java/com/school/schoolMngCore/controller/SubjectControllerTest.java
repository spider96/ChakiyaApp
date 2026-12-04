package com.school.schoolMngCore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.schoolMngCore.dto.SubjectReqDto;
import com.school.schoolMngCore.dto.SubjectRespDto;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.SubjectService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SubjectController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class SubjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SubjectService subjectService;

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
    void getSubjects_allowsTeacherAndAdmin() throws Exception {
        mockUser("teacher1", "ROLE_TEACHER");
        when(subjectService.getSubjects(2L, true)).thenReturn(List.of(
                SubjectRespDto.builder().id(1L).schoolId(2L).name("Physics").code("PHY").active(true).build()
        ));

        mockMvc.perform(get("/api/schools/2/subjects")
                        .param("activeOnly", "true")
                        .header("Authorization", "Bearer tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Physics"));
    }

    @Test
    void createSubject_forbidsTeacherAndAllowsAdmin() throws Exception {
        SubjectReqDto req = SubjectReqDto.builder().name("Mathematics").code("MATH").build();

        mockUser("teacher1", "ROLE_TEACHER");
        mockMvc.perform(post("/api/schools/2/subjects")
                        .header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockUser("admin1", "ROLE_ADMIN");
        when(subjectService.createSubject(eq(2L), any(SubjectReqDto.class))).thenReturn(
                SubjectRespDto.builder().id(3L).schoolId(2L).name("Mathematics").code("MATH").active(true).build()
        );

        mockMvc.perform(post("/api/schools/2/subjects")
                        .header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(3));
    }
}
