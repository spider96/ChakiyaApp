package com.school.schoolMngCore.security;

import com.school.schoolMngCore.controller.ApiComResponse;
import com.school.schoolMngCore.exception.TokenExpiredException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;   // ← Spring auto-injects this

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        log.debug("JwtAuthenticationEntryPoint called - exception: {}", authException.getClass().getSimpleName());

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        String message = "Authentication required";

        if (authException instanceof TokenExpiredException) {
            message = "Token has expired. Please login again.";
        } else if (authException.getMessage() != null) {
            String msg = authException.getMessage().toLowerCase();
            if (msg.contains("invalid") || msg.contains("malformed")) {
                message = "Invalid or malformed token";
            } else {
                message = authException.getMessage();
            }
        }

        ApiComResponse<Void> apiComResponse = ApiComResponse.error(message, null);

        try {
            String json = objectMapper.writeValueAsString(apiComResponse);
            response.getWriter().write(json);
            response.getWriter().flush();           // ← very important
        } catch (Exception e) {
            log.error("Failed to write authentication error response", e);
            // fallback - write minimal response
            response.getWriter().write("{\"success\":false,\"message\":\"Authentication error\"}");
            response.getWriter().flush();
        }
    }
}