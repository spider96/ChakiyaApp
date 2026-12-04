package com.school.schoolMngCore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.schoolMngCore.dto.AvatarUpdateReqDto;
import com.school.schoolMngCore.dto.UserProfileReqDto;
import com.school.schoolMngCore.dto.UserProfileRespDetailsDto;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.UserProfileService;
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

@WebMvcTest(UserProfileController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class UserProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserProfileService userProfileService;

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
    void getMyProfile_returnsProfileForTeacher() throws Exception {
        mockAuthenticatedUser("shiv", "ROLE_TEACHER");

        UserProfileRespDetailsDto dto = new UserProfileRespDetailsDto();
        dto.setId(5L);
        dto.setUserId(21L);
        dto.setUsername("shiv");
        dto.setName("Shiv Kumar");
        dto.setRole("ROLE_TEACHER");

        when(userProfileService.getProfileByUsername("shiv")).thenReturn(dto);

        mockMvc.perform(get("/api/user-profiles/me")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("shiv"))
                .andExpect(jsonPath("$.data.name").value("Shiv Kumar"));
    }

    @Test
    void updateMyAvatar_allowsTeacherToUpdateOnlyAvatar() throws Exception {
        mockAuthenticatedUser("shiv", "ROLE_TEACHER");

        AvatarUpdateReqDto req = AvatarUpdateReqDto.builder()
                .imageUrl("avatar-123.jpg")
                .build();

        UserProfileRespDetailsDto dto = new UserProfileRespDetailsDto();
        dto.setId(5L);
        dto.setUserId(21L);
        dto.setUsername("shiv");
        dto.setImageUrl("avatar-123.jpg");

        when(userProfileService.updateOwnAvatar("shiv", "avatar-123.jpg")).thenReturn(dto);

        mockMvc.perform(patch("/api/user-profiles/me/avatar")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.imageUrl").value("avatar-123.jpg"));
    }

    @Test
    void upsertProfileByUserId_forbiddenForTeacher_succeedsForAdmin() throws Exception {
        UserProfileReqDto req = UserProfileReqDto.builder()
                .name("Shiv Kumar")
                .appointedSubject("Mathematics")
                .build();

        mockAuthenticatedUser("shiv", "ROLE_TEACHER");
        mockMvc.perform(put("/api/user-profiles/user/21")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockAuthenticatedUser("admin1", "ROLE_ADMIN");
        UserProfileRespDetailsDto resp = new UserProfileRespDetailsDto();
        resp.setUserId(21L);
        resp.setName("Shiv Kumar");
        resp.setAppointedSubject("Mathematics");

        when(userProfileService.upsertProfileByUserId(eq(21L), any(UserProfileReqDto.class)))
                .thenReturn(resp);

        mockMvc.perform(put("/api/user-profiles/user/21")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.appointedSubject").value("Mathematics"));
    }
}
