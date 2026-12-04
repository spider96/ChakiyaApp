package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.AvatarUpdateReqDto;
import com.school.schoolMngCore.dto.UserProfileReqDto;
import com.school.schoolMngCore.dto.UserProfileRespDetailsDto;
import com.school.schoolMngCore.dto.UserProfileRespDto;
import com.school.schoolMngCore.service.UserProfileService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

/**
 * REST API for managing user profiles.
 * - ADMIN: full read/create/update/delete for any user's profile.
 * - Authenticated user (/me): read-only full profile + profile picture (avatar) update only.
 */
@Tag(
        name = "User Profile Management",
        description = "Endpoints for creating, updating, and retrieving user profiles. " +
                "Self-service allows viewing own profile and updating only profile picture."
)
@RestController
@RequestMapping("/api/user-profiles")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class UserProfileController {

    private static final Logger logger = LoggerFactory.getLogger(UserProfileController.class);

    private final UserProfileService userProfileService;

    @Operation(
            summary = "Create a new user profile",
            description = "Creates a profile for a user (ADMIN only)."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserProfileRespDto>> createProfile(
            @Parameter(description = "User profile creation payload", required = true)
            @Valid @RequestBody UserProfileReqDto dto) {

        logger.info("Creating profile for userId: {}", dto.getUserId());
        UserProfileRespDto created = userProfileService.createProfile(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiComResponse.success("Profile created successfully", created));
    }

    @Operation(
            summary = "Get my own profile",
            description = "Retrieves the currently authenticated user's profile details."
    )
    @PreAuthorize("isAuthenticated()")
    @GetMapping(
            value = "/me",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserProfileRespDetailsDto>> getMyProfile(
            @Parameter(hidden = true)
            @AuthenticationPrincipal UserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiComResponse.error("Not authenticated"));
        }

        logger.info("Fetching own profile for username: {}", userDetails.getUsername());
        UserProfileRespDetailsDto profile = userProfileService.getProfileByUsername(userDetails.getUsername());
        return ResponseEntity.ok(ApiComResponse.success("Own profile retrieved", profile));
    }

    @Operation(
            summary = "Update my own profile picture",
            description = "Allows the authenticated user to update ONLY their own profile picture (imageUrl)."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Profile picture updated successfully",
                    content = @Content(schema = @Schema(implementation = ApiComResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid image URL"),
            @ApiResponse(responseCode = "401", description = "Not authenticated")
    })
    @PreAuthorize("isAuthenticated()")
    @PatchMapping(
            value = "/me/avatar",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserProfileRespDetailsDto>> updateMyAvatar(
            @Parameter(description = "Avatar imageUrl payload", required = true)
            @Valid @RequestBody AvatarUpdateReqDto dto,

            @Parameter(hidden = true)
            @AuthenticationPrincipal UserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiComResponse.error("Not authenticated"));
        }

        logger.info("Updating own avatar for username: {}", userDetails.getUsername());
        UserProfileRespDetailsDto updated = userProfileService.updateOwnAvatar(
                userDetails.getUsername(),
                dto.getImageUrl()
        );
        return ResponseEntity.ok(ApiComResponse.success("Profile picture updated successfully", updated));
    }

    @Operation(
            summary = "Get user profile by user ID",
            description = "Retrieves detailed profile information for any user. Admin only."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(
            value = "/user/{userId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserProfileRespDetailsDto>> getProfileByUserId(
            @Parameter(description = "ID of the user", required = true, example = "10")
            @PathVariable Long userId) {

        logger.info("Admin fetching profile for userId: {}", userId);
        UserProfileRespDetailsDto profile = userProfileService.getProfileByUserId(userId);
        return ResponseEntity.ok(ApiComResponse.success("Profile retrieved", profile));
    }

    @Operation(
            summary = "Get user profile by username",
            description = "Retrieves detailed profile information by username. Admin only."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(
            value = "/username/{username}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserProfileRespDetailsDto>> getProfileByUsernameForAdmin(
            @Parameter(description = "Username of the user", required = true, example = "shiv")
            @PathVariable String username) {

        logger.info("Admin fetching profile for username: {}", username);
        UserProfileRespDetailsDto profile = userProfileService.getProfileByUsernameForAdmin(username);
        return ResponseEntity.ok(ApiComResponse.success("Profile retrieved", profile));
    }

    @Operation(
            summary = "Create or update full profile for a user by user ID",
            description = "Allows ADMIN to update a teacher's/user's entire profile data by user ID."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(
            value = "/user/{userId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserProfileRespDetailsDto>> upsertProfileByUserId(
            @Parameter(description = "ID of the user", required = true, example = "10")
            @PathVariable Long userId,

            @Parameter(description = "Full profile fields", required = true)
            @Valid @RequestBody UserProfileReqDto dto) {

        logger.info("Admin upserting profile for userId: {}", userId);
        UserProfileRespDetailsDto updated = userProfileService.upsertProfileByUserId(userId, dto);
        return ResponseEntity.ok(ApiComResponse.success("Profile updated successfully", updated));
    }

    @Operation(
            summary = "Update any user's profile by profile ID",
            description = "Allows ADMIN to update any user's profile by profile ID."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(
            value = "/{profileId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<UserProfileRespDto>> updateProfileById(
            @Parameter(description = "ID of the profile to update", required = true, example = "15")
            @PathVariable Long profileId,

            @Parameter(description = "Updated profile fields (partial update supported)", required = true)
            @Valid @RequestBody UserProfileReqDto dto) {

        logger.info("Admin updating profile ID: {}", profileId);
        UserProfileRespDto updated = userProfileService.updateProfile(profileId, dto);
        return ResponseEntity.ok(ApiComResponse.success("Profile updated successfully", updated));
    }

    @Operation(
            summary = "Delete a user profile",
            description = "Permanently removes a user profile record. Admin only."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{profileId}")
    public ResponseEntity<ApiComResponse<Void>> deleteProfile(
            @Parameter(description = "ID of the profile to delete", required = true, example = "15")
            @PathVariable Long profileId) {

        logger.warn("Admin deleting profile ID: {}", profileId);
        userProfileService.deleteProfile(profileId);
        return ResponseEntity.ok(ApiComResponse.success("Profile deleted successfully"));
    }
}
