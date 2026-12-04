package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.SchoolClassReqDto;
import com.school.schoolMngCore.dto.SchoolClassRespDto;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.service.SchoolClassService;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing school classes (sections) within a school.
 * All endpoints are protected with role-based authorization.
 */
@Tag(
        name = "School Class Management",
        description = "Endpoints for creating, updating, retrieving, deactivating, and deleting school classes. " +
                "Classes represent sections like Class 10 - A for a specific academic year."
)
@RestController
@RequestMapping("/api/schools/{schoolId}/classes")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth") // If using JWT authentication
public class SchoolClassController {

    private static final Logger logger = LoggerFactory.getLogger(SchoolClassController.class);

    private final SchoolClassService schoolClassService;

    @Operation(
            summary = "Create a new school class",
            description = "Creates a new class/section in the specified school. " +
                    "Class name, section, and academic year combination must be unique per school."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Class created successfully",
                    content = @Content(schema = @Schema(implementation = ApiComResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid input or duplicate class/section/year"),
            @ApiResponse(responseCode = "404", description = "School not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<SchoolClassRespDto>> createSchoolClass(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "Class creation payload", required = true)
            @Valid @RequestBody SchoolClassReqDto request) {

        logger.info("Creating class for schoolId: {} with name: {}-{}", schoolId, request.getClassName(), request.getSection());

        try {
            SchoolClassRespDto response = schoolClassService.createClass(schoolId, request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiComResponse.success("Class created successfully", response));
        } catch (Exception e) {
            logger.error("Error creating class: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Get all classes in a school (paginated)",
            description = "Returns a paginated list of all classes in the specified school."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated list of classes",
                    content = @Content(schema = @Schema(implementation = ApiComResponse.class))
            ),
            @ApiResponse(responseCode = "404", description = "School not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Page<SchoolClassRespDto>>> getAllSchoolClasses(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "Pagination parameters (page, size, sort)", example = "page=0&size=20&sort=className,asc")
            Pageable pageable) {

        logger.info("Fetching all classes for schoolId: {} (paginated)", schoolId);

        try {
            Page<SchoolClassRespDto> classes = schoolClassService.getAllClassesBySchool(schoolId, pageable);
            return ResponseEntity.ok(ApiComResponse.success("Classes fetched successfully", classes));
        } catch (Exception e) {
            logger.error("Error fetching classes: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Get all active classes in a school",
            description = "Returns a list of currently active classes (sections) in the specified school."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of active classes"),
            @ApiResponse(responseCode = "404", description = "School not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(value = "/active", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<SchoolClassRespDto>>> getActiveSchoolClasses(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId) {

        logger.info("Fetching active classes for schoolId: {}", schoolId);

        try {
            List<SchoolClassRespDto> classes = schoolClassService.getActiveClasses(schoolId);
            return ResponseEntity.ok(ApiComResponse.success("Active classes fetched successfully", classes));
        } catch (Exception e) {
            logger.error("Error fetching active classes: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Get details of a specific class",
            description = "Retrieves detailed information about a single class by its ID."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Class details retrieved"),
            @ApiResponse(responseCode = "400", description = "Class does not belong to the specified school"),
            @ApiResponse(responseCode = "404", description = "Class not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(value = "/{classId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<SchoolClassRespDto>> getSchoolClassById(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the class", required = true, example = "5")
            @PathVariable Long classId) {

        logger.info("Fetching class ID: {} for schoolId: {}", classId, schoolId);

        try {
            SchoolClassRespDto response = schoolClassService.getById(classId);
            if (!response.getSchoolId().equals(schoolId)) {
                throw new BadRequestException("Class does not belong to this school");
            }
            return ResponseEntity.ok(ApiComResponse.success("Class fetched successfully", response));
        } catch (Exception e) {
            logger.error("Error fetching class: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Update an existing school class",
            description = "Updates class details (name, section, academic year, etc.)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Class updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input or class belongs to different school"),
            @ApiResponse(responseCode = "404", description = "Class not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(
            value = "/{classId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<SchoolClassRespDto>> updateSchoolClass(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the class to update", required = true, example = "5")
            @PathVariable Long classId,

            @Parameter(description = "Updated class details", required = true)
            @Valid @RequestBody SchoolClassReqDto request) {

        logger.info("Updating class ID: {} for schoolId: {}", classId, schoolId);

        try {
            SchoolClassRespDto response = schoolClassService.updateClass(classId, request);
            if (!response.getSchoolId().equals(schoolId)) {
                throw new BadRequestException("Class does not belong to this school");
            }
            return ResponseEntity.ok(ApiComResponse.success("Class updated successfully", response));
        } catch (Exception e) {
            logger.error("Error updating class: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Deactivate a school class",
            description = "Sets the class status to inactive (soft deactivate). " +
                    "Students can still be enrolled but class won't appear in active lists."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Class deactivated successfully"),
            @ApiResponse(responseCode = "404", description = "Class not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping(value = "/{classId}/deactivate", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> deactivateSchoolClass(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the class to deactivate", required = true, example = "5")
            @PathVariable Long classId) {

        logger.info("Deactivating class ID: {} for schoolId: {}", classId, schoolId);

        try {
            schoolClassService.deactivateClass(classId);
            return ResponseEntity.ok(ApiComResponse.success("Class deactivated successfully"));
        } catch (Exception e) {
            logger.error("Error deactivating class: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping(value = "/{classId}/activate", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> activateSchoolClass(
            @PathVariable Long schoolId,
            @PathVariable Long classId) {

        logger.info("Activating class ID: {} for schoolId: {}", classId, schoolId);
        schoolClassService.activateClass(classId);
        return ResponseEntity.ok(ApiComResponse.success("Class activated successfully"));
    }

    @Operation(
            summary = "Delete a school class",
            description = "Permanently removes a class record. " +
                    "Use with caution — only allowed for ADMIN role. " +
                    "Consider deactivating instead of deleting in production."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Class deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Class not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{classId}")
    public ResponseEntity<ApiComResponse<Void>> deleteSchoolClass(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the class to delete", required = true, example = "5")
            @PathVariable Long classId) {

        logger.warn("Deleting class ID: {} for schoolId: {}", classId, schoolId);

        try {
            schoolClassService.deleteClass(classId);
            return ResponseEntity.ok(ApiComResponse.success("Class deleted successfully"));
        } catch (Exception e) {
            logger.error("Error deleting class: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }
}