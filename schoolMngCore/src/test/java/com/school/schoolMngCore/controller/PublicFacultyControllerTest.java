package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.PublicFacultyDto;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.PublicFacultyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PublicFacultyController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class PublicFacultyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PublicFacultyService publicFacultyService;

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
    void getSchoolFaculty_allowsAnonymousGuest() throws Exception {
        PublicFacultyDto dto = PublicFacultyDto.builder()
                .userId(10L)
                .name("Saurabh Kumar")
                .appointedSubject("Math")
                .experienceYears(15)
                .photoUrl("http://localhost:8080/api/upload/view?file=a.jpg&exp=123&sig=xyz")
                .build();

        when(publicFacultyService.getPublicFacultyBySchool(eq(2L), anyString()))
                .thenReturn(List.of(dto));

        mockMvc.perform(get("/api/schools/2/faculty"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].name").value("Saurabh Kumar"))
                .andExpect(jsonPath("$.data[0].appointedSubject").value("Math"))
                .andExpect(jsonPath("$.data[0].experienceYears").value(15));
    }

    @Test
    void getSchoolFaculty_allowsAuthenticatedStudentAndTeacher() throws Exception {
        mockAuthenticatedUser("student1", "ROLE_STUDENT");
        when(publicFacultyService.getPublicFacultyBySchool(eq(2L), anyString()))
                .thenReturn(List.of(PublicFacultyDto.builder().userId(11L).name("S. Verma").build()));

        mockMvc.perform(get("/api/schools/2/faculty")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("S. Verma"));
    }
}
