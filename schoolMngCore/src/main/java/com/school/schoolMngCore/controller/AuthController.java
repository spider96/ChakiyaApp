package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.LoginReqDto;
import com.school.schoolMngCore.dto.LoginRespDto;
import com.school.schoolMngCore.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication endpoints for user login.
 * Handles JWT-based authentication for all roles (SYSADMIN, ADMIN, TEACHER, STUDENT, PARENT).
 */
@Tag(
        name = "Authentication",
        description = "Endpoints for user authentication. " +
                "Returns JWT token upon successful login to be used in subsequent requests."
)
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(
            summary = "User login",
            description = "Authenticates a user with username and password. " +
                    "On success, returns a JWT token along with user details and roles."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Login successful - JWT token returned",
                    content = @Content(schema = @Schema(implementation = LoginRespDto.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid username or password format"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials or account disabled"),
            @ApiResponse(responseCode = "403", description = "Account locked or inactive"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping(
            value = "/login",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<LoginRespDto> login(
            @Parameter(description = "Login credentials (username and password)", required = true)
            @Valid @RequestBody LoginReqDto loginRequest) {

        LoginRespDto response = authService.login(loginRequest);

        return ResponseEntity.ok(response);
    }

    // Optional: Add a logout endpoint if you implement token blacklisting or refresh tokens
    // @PostMapping("/logout")
    // public ResponseEntity<Void> logout(...) { ... }
}