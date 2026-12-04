package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.PasswordResetReqDto;
import com.school.schoolMngCore.dto.UserReqDto;
import com.school.schoolMngCore.dto.UserRespDto;
import com.school.schoolMngCore.enums.UserRole;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.service.UserService;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST API for user management (SYSADMIN, ADMIN, TEACHER roles).
 * Includes creation of different user types, updates, status toggling, deletion, and self-info.
 */
@Tag(
        name = "User Management",
        description = "Endpoints for creating, updating, deleting, and retrieving users. " +
                "Supports hierarchical roles: SYSADMIN -> ADMIN -> TEACHER."
)
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    @Operation(
            summary = "Bootstrap: Create initial SYSADMIN",
            description = "Special endpoint to create the first system administrator (SYSADMIN). " +
                    "No authentication required - intended for initial setup only."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "SYSADMIN created successfully",
                    content = @Content(schema = @Schema(implementation = ApiComResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid data or SYSADMIN already exists"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping(
            value = "/create-sysadmin",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<String>> createSysAdmin(
            @Parameter(description = "SYSADMIN creation payload", required = true)
            @Valid @RequestBody UserReqDto request) {

        logger.info("Attempting to create sysadmin with username: {}", request.getUsername());

        try {
            request.setRole(UserRole.ROLE_SYSADMIN);
            userService.createUser(request, null);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiComResponse.success("SysAdmin created successfully", "Success"));
        } catch (Exception e) {
            logger.error("Error creating sysadmin: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Create a new school ADMIN",
            description = "SYSADMIN-only endpoint to create an administrator for a specific school."
    )
    @PreAuthorize("hasRole('SYSADMIN')")
    @PostMapping(
            value = "/create-admin/{schoolId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserRespDto>> createAdmin(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId,

            @Parameter(description = "ADMIN creation payload", required = true)
            @Valid @RequestBody UserReqDto request) {

        logger.info("Attempting to create admin for schoolId: {} with username: {}", schoolId, request.getUsername());

        request.setRole(UserRole.ROLE_ADMIN);
        UserRespDto created = userService.createUser(request, schoolId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiComResponse.success("Admin created successfully", created));
    }

    @Operation(
            summary = "Create a new TEACHER",
            description = "ADMIN-only endpoint to create a teacher account and initialize their profile for the school."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            value = "/create-teacher/{schoolId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserRespDto>> createTeacher(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId,

            @Parameter(description = "TEACHER creation payload", required = true)
            @Valid @RequestBody UserReqDto request) {

        logger.info("Attempting to create teacher for schoolId: {} with username: {}", schoolId, request.getUsername());

        request.setRole(UserRole.ROLE_TEACHER);
        UserRespDto created = userService.createUser(request, schoolId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiComResponse.success("Teacher created successfully", created));
    }

    @Operation(
            summary = "Get teacher details by ID",
            description = "Retrieves information about a specific teacher."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(
            value = "/teachers/{teacherId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserRespDto>> getTeacherById(
            @Parameter(description = "ID of the teacher", required = true, example = "10")
            @PathVariable Long teacherId) {

        logger.info("Fetching teacher by ID: {}", teacherId);

        UserRespDto user = userService.getUserById(teacherId);
        if (!UserRole.ROLE_TEACHER.equals(user.getRole())) {
            throw new BadRequestException("User is not a teacher");
        }
        return ResponseEntity.ok(ApiComResponse.success("Teacher fetched successfully", user));
    }

    @Operation(
            summary = "Get all teachers in a school",
            description = "Returns list of all teachers belonging to the specified school with profile summary."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(
            value = "/teachers/school/{schoolId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<List<UserRespDto>>> getTeachersBySchool(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId) {

        logger.info("Fetching teachers for schoolId: {}", schoolId);

        List<UserRespDto> teachers = userService.getUsersBySchoolAndRole(schoolId, UserRole.ROLE_TEACHER);
        return ResponseEntity.ok(ApiComResponse.success("Teachers fetched successfully", teachers));
    }

    @Operation(
            summary = "Update user details",
            description = "Updates an existing user's basic account information."
    )
    @PreAuthorize("hasAnyRole('SYSADMIN', 'ADMIN')")
    @PutMapping(
            value = "/update/{userId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserRespDto>> updateUser(
            @Parameter(description = "ID of the user to update", required = true, example = "10")
            @PathVariable Long userId,

            @Parameter(description = "Updated user details", required = true)
            @Valid @RequestBody UserReqDto request) {

        logger.info("Updating user with ID: {}", userId);

        UserRespDto updatedUser = userService.updateUser(userId, request);
        return ResponseEntity.ok(ApiComResponse.success("User updated successfully", updatedUser));
    }

    @Operation(
            summary = "Enable or disable a user account",
            description = "Soft-enables or disables a user account (ADMIN/SYSADMIN only)."
    )
    @PreAuthorize("hasAnyRole('SYSADMIN', 'ADMIN')")
    @PatchMapping(
            value = "/{userId}/status",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserRespDto>> updateUserStatus(
            @Parameter(description = "ID of the user", required = true, example = "10")
            @PathVariable Long userId,

            @Parameter(description = "Whether the account is enabled", required = true)
            @RequestParam boolean enabled) {

        logger.info("Updating user status for ID: {} -> {}", userId, enabled);
        UserRespDto updatedUser = userService.updateUserStatus(userId, enabled);
        return ResponseEntity.ok(ApiComResponse.success("User status updated successfully", updatedUser));
    }

    @Operation(
            summary = "Reset a user's password",
            description = "Allows ADMIN/SYSADMIN to reset a user's password."
    )
    @PreAuthorize("hasAnyRole('SYSADMIN', 'ADMIN')")
    @PatchMapping(
            value = "/{userId}/reset-password",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<Void>> resetPassword(
            @Parameter(description = "ID of the user", required = true, example = "10")
            @PathVariable Long userId,

            @Valid @RequestBody PasswordResetReqDto request) {

        logger.info("Resetting password for user ID: {}", userId);
        userService.resetPassword(userId, request.getNewPassword());
        return ResponseEntity.ok(ApiComResponse.success("Password reset successfully"));
    }

    @Operation(
            summary = "Delete a user",
            description = "Permanently removes a user account and associated profile."
    )
    @PreAuthorize("hasAnyRole('SYSADMIN', 'ADMIN')")
    @DeleteMapping("/{userId}")
    public ResponseEntity<ApiComResponse<Void>> deleteUser(
            @Parameter(description = "ID of the user to delete", required = true, example = "10")
            @PathVariable Long userId) {

        logger.info("Deleting user with ID: {}", userId);
        userService.deleteUser(userId);
        return ResponseEntity.ok(ApiComResponse.success("User deleted successfully"));
    }

    @Operation(
            summary = "Get current authenticated user info",
            description = "Returns basic information about the currently logged-in user."
    )
    @GetMapping(
            value = "/me",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<String>> whoAmI(
            @Parameter(hidden = true)
            @AuthenticationPrincipal UserDetails userDetails) {

        if (userDetails == null) {
            logger.warn("Unauthenticated access to /me");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiComResponse.error("Not authenticated"));
        }

        String authorities = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(", "));

        String responseText = "Username: " + userDetails.getUsername() + "\n" +
                "Authorities: " + authorities + "\n" +
                "Enabled: " + userDetails.isEnabled();

        logger.info("User info requested for: {}", userDetails.getUsername());

        return ResponseEntity.ok(ApiComResponse.success("User info fetched", responseText));
    }
}
