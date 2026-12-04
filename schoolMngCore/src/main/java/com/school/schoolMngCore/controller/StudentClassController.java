package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.StudentClassReqDto;
import com.school.schoolMngCore.dto.StudentClassRespDto;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.service.StudentClassService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing student enrollments (Student ↔ Class relationships).
 * Handles enrollment, roll number updates, promotion, deactivation, and queries.
 */
@Tag(
        name = "Student Enrollment Management",
        description = "Endpoints for enrolling students into classes, managing roll numbers, " +
                "promoting students, deactivating enrollments, and querying current/active enrollments."
)
@RestController
@RequestMapping("/api/v1/schools/{schoolId}/enrollments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth") // Remove if not using JWT
public class StudentClassController {

    private static final Logger logger = LoggerFactory.getLogger(StudentClassController.class);

    private final StudentClassService studentClassService;

    @Operation(
            summary = "Enroll a student into a class",
            description = "Creates a new enrollment record for a student in a specific class. " +
                    "Validates school ownership, uniqueness per academic year, and roll number conflicts."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Student enrolled successfully",
                    content = @Content(schema = @Schema(implementation = ApiComResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request, duplicate enrollment, or roll number conflict"),
            @ApiResponse(responseCode = "404", description = "Student or class not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<StudentClassRespDto>> enrollStudent(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "Enrollment request payload (studentId + classId + optional rollNumber)", required = true)
            @Valid @RequestBody StudentClassReqDto request) {

        logger.info("Enrolling studentId: {} into classId: {} for schoolId: {}",
                request.getStudentId(), request.getSchoolClassId(), schoolId);

        try {
            StudentClassRespDto response = studentClassService.assignStudentToClass(schoolId, request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiComResponse.success("Student enrolled successfully", response));
        } catch (Exception e) {
            logger.error("Enrollment failed: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Get current active enrollment of a student",
            description = "Returns the student's currently active class enrollment. " +
                    "Accessible to ADMIN, TEACHER, STUDENT, and PARENT roles."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Current enrollment retrieved"),
            @ApiResponse(responseCode = "404", description = "No active enrollment found"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    @GetMapping(
            value = "/student/{studentId}/current",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<StudentClassRespDto>> getCurrentEnrollment(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the student", required = true, example = "10")
            @PathVariable Long studentId,

            @Parameter(hidden = true) // Not shown in Swagger UI
            @AuthenticationPrincipal UserDetails userDetails) {

        logger.info("Fetching current class for studentId: {} (requested by: {})", studentId, userDetails.getUsername());

        try {
            StudentClassRespDto response = studentClassService.getCurrentEnrollment(studentId);
            // Uncomment if you want strict school check
            // if (!response.getSchoolId().equals(schoolId)) {
            //     throw new BadRequestException("Enrollment does not belong to this school");
            // }
            return ResponseEntity.ok(ApiComResponse.success("Current enrollment fetched", response));
        } catch (Exception e) {
            logger.error("Failed to get current enrollment: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Get all active students in a class",
            description = "Returns list of currently enrolled (active) students in the specified class."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Active students retrieved"),
            @ApiResponse(responseCode = "404", description = "Class not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(
            value = "/class/{classId}/active",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<List<StudentClassRespDto>>> getActiveStudentsInClass(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the class", required = true, example = "5")
            @PathVariable Long classId) {

        logger.info("Fetching active students for classId: {} in schoolId: {}", classId, schoolId);

        try {
            List<StudentClassRespDto> students = studentClassService.getActiveStudentsByClass(classId);
            return ResponseEntity.ok(ApiComResponse.success("Active students fetched", students));
        } catch (Exception e) {
            logger.error("Error fetching active students: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Get paginated list of all enrollments in a class",
            description = "Returns paginated enrollments (active + inactive) for a class. Admin only."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated enrollments retrieved",
                    content = @Content(schema = @Schema(implementation = ApiComResponse.class))
            ),
            @ApiResponse(responseCode = "404", description = "Class not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(
            value = "/class/{classId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<Page<StudentClassRespDto>>> getAllEnrollmentsInClass(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the class", required = true, example = "5")
            @PathVariable Long classId,

            @Parameter(description = "Pagination parameters (page, size, sort)", example = "page=0&size=20&sort=rollNumber,asc")
            Pageable pageable) {

        logger.info("Paginated enrollments for classId: {} in schoolId: {}", classId, schoolId);

        try {
            Page<StudentClassRespDto> page = studentClassService.getEnrollmentsByClass(classId, pageable);
            return ResponseEntity.ok(ApiComResponse.success("Enrollments fetched", page));
        } catch (Exception e) {
            logger.error("Error fetching enrollments: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Update roll number of an enrollment",
            description = "Updates the roll number for a specific enrollment record. " +
                    "Ensures roll number uniqueness within the class."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Roll number updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid or duplicate roll number"),
            @ApiResponse(responseCode = "404", description = "Enrollment not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping(
            value = "/{enrollmentId}/roll-number",
            consumes = MediaType.TEXT_PLAIN_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<StudentClassRespDto>> updateRollNumber(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the enrollment record", required = true, example = "15")
            @PathVariable Long enrollmentId,

            @Parameter(description = "New roll number (plain text)", required = true, example = "R045")
            @RequestBody String rollNumber) {

        logger.info("Updating roll number for enrollmentId: {} to {}", enrollmentId, rollNumber);

        try {
            StudentClassRespDto updated = studentClassService.updateRollNumber(enrollmentId, rollNumber);
            if (!updated.getSchoolId().equals(schoolId)) {
                throw new BadRequestException("Enrollment does not belong to this school");
            }
            return ResponseEntity.ok(ApiComResponse.success("Roll number updated", updated));
        } catch (Exception e) {
            logger.error("Failed to update roll number: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Promote student to a new class",
            description = "Deactivates current enrollment and creates a new one in the target class. " +
                    "Used for class promotion at the end of academic year."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Student promoted successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid promotion request or validation failed"),
            @ApiResponse(responseCode = "404", description = "Old enrollment or new class not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            value = "/{enrollmentId}/promote",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<StudentClassRespDto>> promoteStudent(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the current enrollment to promote from", required = true, example = "15")
            @PathVariable Long enrollmentId,

            @Parameter(description = "New enrollment request (new classId + optional rollNumber)", required = true)
            @Valid @RequestBody StudentClassReqDto newEnrollmentRequest) {

        logger.info("Promoting enrollmentId: {} to new classId: {}", enrollmentId, newEnrollmentRequest.getSchoolClassId());

        try {
            StudentClassRespDto promoted = studentClassService.promoteStudent(schoolId, enrollmentId, newEnrollmentRequest);
            return ResponseEntity.ok(ApiComResponse.success("Student promoted successfully", promoted));
        } catch (Exception e) {
            logger.error("Promotion failed: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }

    @Operation(
            summary = "Deactivate (remove) a student's enrollment",
            description = "Marks an enrollment as inactive (soft delete). " +
                    "Student is no longer considered enrolled in the class."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Enrollment deactivated successfully"),
            @ApiResponse(responseCode = "404", description = "Enrollment not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin only")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping(
            value = "/{enrollmentId}/deactivate",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiComResponse<Void>> deactivateEnrollment(
            @Parameter(description = "ID of the school", required = true, example = "1")
            @PathVariable Long schoolId,

            @Parameter(description = "ID of the enrollment to deactivate", required = true, example = "15")
            @PathVariable Long enrollmentId) {

        logger.info("Deactivating enrollmentId: {}", enrollmentId);

        try {
            studentClassService.deactivateEnrollment(enrollmentId);
            return ResponseEntity.ok(ApiComResponse.success("Enrollment deactivated"));
        } catch (Exception e) {
            logger.error("Deactivation failed: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiComResponse.error(e.getMessage()));
        }
    }
}