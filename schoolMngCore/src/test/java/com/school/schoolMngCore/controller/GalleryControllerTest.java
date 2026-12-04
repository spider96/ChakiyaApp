package com.school.schoolMngCore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.schoolMngCore.dto.BannerSelectionReqDto;
import com.school.schoolMngCore.dto.GalleryImageCreateReqDto;
import com.school.schoolMngCore.dto.GalleryImageRespDto;
import com.school.schoolMngCore.exception.GlobalExceptionHandler;
import com.school.schoolMngCore.security.*;
import com.school.schoolMngCore.service.GalleryService;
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

@WebMvcTest(GalleryController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class GalleryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GalleryService galleryService;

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
    void getGalleryAndBanners_allowAnonymousGuest() throws Exception {
        GalleryImageRespDto item = GalleryImageRespDto.builder()
                .id(1L)
                .schoolId(2L)
                .fileName("campus.jpg")
                .imageUrl("http://localhost:8080/api/upload/view?file=campus.jpg")
                .banner(true)
                .bannerOrder(1)
                .build();

        when(galleryService.getGalleryImages(eq(2L), any())).thenReturn(List.of(item));
        when(galleryService.getBannerImages(eq(2L), any())).thenReturn(List.of(item));

        mockMvc.perform(get("/api/schools/2/gallery"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].fileName").value("campus.jpg"));

        mockMvc.perform(get("/api/schools/2/gallery/banners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].banner").value(true));
    }

    @Test
    void adminEndpoints_forbidTeacherAndAllowAdmin() throws Exception {
        mockAuthenticatedUser("teacher1", "ROLE_TEACHER");

        GalleryImageCreateReqDto createReq = GalleryImageCreateReqDto.builder()
                .fileName("campus.jpg")
                .title("Campus")
                .build();

        mockMvc.perform(post("/api/schools/2/gallery")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isForbidden());

        mockAuthenticatedUser("admin1", "ROLE_ADMIN");
        GalleryImageRespDto created = GalleryImageRespDto.builder()
                .id(5L)
                .schoolId(2L)
                .fileName("campus.jpg")
                .title("Campus")
                .build();
        when(galleryService.addGalleryImage(eq(2L), any(), eq("admin1"), any())).thenReturn(created);

        mockMvc.perform(post("/api/schools/2/gallery")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(5));
    }

    @Test
    void updateBanners_validatesMaxThree() throws Exception {
        mockAuthenticatedUser("admin1", "ROLE_ADMIN");

        BannerSelectionReqDto tooMany = BannerSelectionReqDto.builder()
                .imageIds(List.of(1L, 2L, 3L, 4L))
                .build();

        mockMvc.perform(put("/api/schools/2/gallery/banners")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tooMany)))
                .andExpect(status().isBadRequest());
    }
}
