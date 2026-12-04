package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.NoticeReqDto;
import com.school.schoolMngCore.dto.NoticeRespDto;
import com.school.schoolMngCore.service.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing school notices.
 * Public endpoints expose active notices for guests/students;
 * management endpoints require ADMIN or TEACHER roles.
 */
@Tag(
        name = "Notice Management",
        description = "Endpoints for creating, updating, viewing, and deleting school notices."
)
@RestController
@RequestMapping("/api/schools/{schoolId}/notices")
@RequiredArgsConstructor
public class NoticeController {

    private static final Logger logger = LoggerFactory.getLogger(NoticeController.class);

    private final NoticeService noticeService;

    @Operation(
            summary = "Get active notices for a school",
            description = "Public endpoint returning active notices (validTill is null or >= today), newest first."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Active notices retrieved"),
            @ApiResponse(responseCode = "404", description = "School not found")
    })
    @GetMapping(value = "/active", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<NoticeRespDto>>> getActiveNotices(
            @Parameter(description = "School ID", required = true, example = "2")
            @PathVariable Long schoolId) {
        logger.info("Fetching active notices for schoolId: {}", schoolId);
        List<NoticeRespDto> notices = noticeService.getActiveNotices(schoolId);
        return ResponseEntity.ok(ApiComResponse.success("Active notices fetched successfully", notices));
    }

    @Operation(
            summary = "Get all notices for a school",
            description = "Returns all notices (active and expired) for management. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Notices retrieved"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "School not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<NoticeRespDto>>> getAllNotices(
            @Parameter(description = "School ID", required = true, example = "2")
            @PathVariable Long schoolId) {
        logger.info("Fetching all notices for schoolId: {}", schoolId);
        List<NoticeRespDto> notices = noticeService.getAllNotices(schoolId);
        return ResponseEntity.ok(ApiComResponse.success("Notices fetched successfully", notices));
    }

    @Operation(
            summary = "Get a specific notice by ID",
            description = "Public endpoint returning a single notice belonging to the school."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Notice retrieved"),
            @ApiResponse(responseCode = "404", description = "Notice not found")
    })
    @GetMapping(value = "/{noticeId:[0-9]+}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<NoticeRespDto>> getNoticeById(
            @Parameter(description = "School ID", required = true, example = "2")
            @PathVariable Long schoolId,

            @Parameter(description = "Notice ID", required = true, example = "1")
            @PathVariable Long noticeId) {
        logger.info("Fetching noticeId: {} for schoolId: {}", noticeId, schoolId);
        NoticeRespDto notice = noticeService.getNoticeById(schoolId, noticeId);
        return ResponseEntity.ok(ApiComResponse.success("Notice fetched successfully", notice));
    }

    @Operation(
            summary = "Create a new notice",
            description = "Creates and publishes a notice for the specified school. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Notice created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "School not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<NoticeRespDto>> createNotice(
            @Parameter(description = "School ID", required = true, example = "2")
            @PathVariable Long schoolId,

            @Parameter(description = "Notice creation payload", required = true)
            @Valid @RequestBody NoticeReqDto request) {
        logger.info("Creating notice for schoolId: {}", schoolId);
        NoticeRespDto created = noticeService.publishNotice(schoolId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiComResponse.success("Notice created successfully", created));
    }

    @Operation(
            summary = "Update an existing notice",
            description = "Updates title, shortDescription, description, or validTill. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Notice updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Notice not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(
            value = "/{noticeId:[0-9]+}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<NoticeRespDto>> updateNotice(
            @Parameter(description = "School ID", required = true, example = "2")
            @PathVariable Long schoolId,

            @Parameter(description = "Notice ID", required = true, example = "1")
            @PathVariable Long noticeId,

            @Parameter(description = "Notice update payload", required = true)
            @Valid @RequestBody NoticeReqDto request) {
        logger.info("Updating noticeId: {} for schoolId: {}", noticeId, schoolId);
        NoticeRespDto updated = noticeService.updateNotice(schoolId, noticeId, request);
        return ResponseEntity.ok(ApiComResponse.success("Notice updated successfully", updated));
    }

    @Operation(
            summary = "Delete a notice",
            description = "Deletes a notice from the specified school. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Notice deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Notice not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping(value = "/{noticeId:[0-9]+}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> deleteNotice(
            @Parameter(description = "School ID", required = true, example = "2")
            @PathVariable Long schoolId,

            @Parameter(description = "Notice ID", required = true, example = "1")
            @PathVariable Long noticeId) {
        logger.info("Deleting noticeId: {} for schoolId: {}", noticeId, schoolId);
        noticeService.deleteNotice(schoolId, noticeId);
        return ResponseEntity.ok(ApiComResponse.success("Notice deleted successfully"));
    }
}
