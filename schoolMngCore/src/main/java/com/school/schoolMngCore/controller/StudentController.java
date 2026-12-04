package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.StudentReqDto;
import com.school.schoolMngCore.dto.StudentRespDto;
import com.school.schoolMngCore.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing students within a school.
 * Supports create, update, retrieve, soft delete (archive), restore, and
 * permanent hard delete.
 */
@Tag(name = "Student Management", description = "Endpoints for creating, updating, archiving (soft delete), restoring, and permanently deleting students.")
@RestController
@RequestMapping("/api/students/{schoolId}")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class StudentController {

        private final StudentService studentService;

        @Operation(summary = "Create a new student")
        @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
        @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<ApiComResponse<StudentRespDto>> createStudent(
                        @Parameter(description = "ID of the school", required = true, example = "2") @PathVariable Long schoolId,

                        @Valid @RequestBody StudentReqDto student) {

                StudentRespDto createdStudent = studentService.createStudent(schoolId, student);
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiComResponse.success("Student created successfully", createdStudent));
        }

        @Operation(summary = "Update an existing student")
        @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
        @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<ApiComResponse<StudentRespDto>> updateStudent(
                        @PathVariable Long schoolId,
                        @PathVariable Long id,
                        @Valid @RequestBody StudentReqDto student) {

                StudentRespDto updatedStudent = studentService.updateStudent(schoolId, id, student);
                return ResponseEntity.ok(ApiComResponse.success("Student updated successfully", updatedStudent));
        }

        @Operation(summary = "Get details of a specific student")
        @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
        @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<ApiComResponse<StudentRespDto>> getStudent(
                        @PathVariable Long schoolId,
                        @PathVariable Long id) {

                StudentRespDto student = studentService.getStudentById(schoolId, id);
                return ResponseEntity.ok(ApiComResponse.success("Student retrieved successfully", student));
        }

        @Operation(summary = "Get students in a school", description = "Filter by status: ACTIVE (default), INACTIVE (archived), or ALL.")
        @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
        @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<ApiComResponse<List<StudentRespDto>>> getAllStudents(
                        @PathVariable Long schoolId,
                        @RequestParam(defaultValue = "ACTIVE") String status) {

                List<StudentRespDto> students = studentService.getAllStudentsBySchool(schoolId, status);
                return ResponseEntity.ok(ApiComResponse.success("Students retrieved successfully", students));
        }

        @Operation(summary = "Soft delete (archive) a student", description = "Marks student inactive, records audit metadata, and deactivates active class enrollment while preserving attendance history.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Student archived successfully"),
                        @ApiResponse(responseCode = "404", description = "Student not found"),
                        @ApiResponse(responseCode = "403", description = "Forbidden")
        })
        @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
        @DeleteMapping("/{id}")
        public ResponseEntity<ApiComResponse<Void>> softDeleteStudent(
                        @PathVariable Long schoolId,
                        @PathVariable Long id,
                        @AuthenticationPrincipal UserDetails userDetails) {

                String actor = userDetails != null ? userDetails.getUsername() : "system";
                studentService.softDeleteStudent(schoolId, id, actor);
                return ResponseEntity.ok(ApiComResponse.success("Student archived (soft-deleted) successfully", null));
        }

        @Operation(summary = "Deactivate (soft delete) a student")
        @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
        @PatchMapping("/{id}/deactivate")
        public ResponseEntity<ApiComResponse<Void>> deactivateStudent(
                        @PathVariable Long schoolId,
                        @PathVariable Long id,
                        @AuthenticationPrincipal UserDetails userDetails) {

                String actor = userDetails != null ? userDetails.getUsername() : "system";
                studentService.softDeleteStudent(schoolId, id, actor);
                return ResponseEntity.ok(ApiComResponse.success("Student deactivated successfully", null));
        }

        @Operation(summary = "Restore an archived student (Admin only)")
        @PreAuthorize("hasRole('ADMIN')")
        @PatchMapping(value = "/{id}/restore", produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<ApiComResponse<StudentRespDto>> restoreStudent(
                        @PathVariable Long schoolId,
                        @PathVariable Long id) {

                StudentRespDto restored = studentService.restoreStudent(schoolId, id);
                return ResponseEntity.ok(ApiComResponse.success("Student restored successfully", restored));
        }

        @Operation(summary = "Permanently hard-delete a student (Admin only)", description = "Cascades deletion through attendance, class enrollments, and student record. Irreversible.")
        @PreAuthorize("hasRole('ADMIN')")
        @DeleteMapping("/{id}/permanent")
        public ResponseEntity<ApiComResponse<Void>> hardDeleteStudent(
                        @PathVariable Long schoolId,
                        @PathVariable Long id) {

                studentService.hardDeleteStudent(schoolId, id);
                return ResponseEntity.ok(ApiComResponse.success("Student permanently deleted", null));
        }
}
