package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.SubjectReqDto;
import com.school.schoolMngCore.dto.SubjectRespDto;
import com.school.schoolMngCore.service.SubjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Subject Master Management", description = "School-wide subject catalog endpoints.")
@RestController
@RequestMapping("/api/schools/{schoolId}/subjects")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class SubjectController {

    private final SubjectService subjectService;

    @Operation(summary = "List master subjects for a school")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<SubjectRespDto>>> getSubjects(
            @PathVariable Long schoolId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Subjects fetched successfully",
                subjectService.getSubjects(schoolId, activeOnly)
        ));
    }

    @Operation(summary = "Create a master subject (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<SubjectRespDto>> createSubject(
            @PathVariable Long schoolId,
            @Valid @RequestBody SubjectReqDto request) {
        SubjectRespDto created = subjectService.createSubject(schoolId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiComResponse.success("Subject created successfully", created));
    }

    @Operation(summary = "Update a master subject (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(value = "/{subjectId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<SubjectRespDto>> updateSubject(
            @PathVariable Long schoolId,
            @PathVariable Long subjectId,
            @Valid @RequestBody SubjectReqDto request) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Subject updated successfully",
                subjectService.updateSubject(schoolId, subjectId, request)
        ));
    }

    @Operation(summary = "Toggle active state of a master subject (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping(value = "/{subjectId}/toggle-active", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<SubjectRespDto>> toggleActive(
            @PathVariable Long schoolId,
            @PathVariable Long subjectId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Subject status updated successfully",
                subjectService.toggleSubjectActive(schoolId, subjectId)
        ));
    }

    @Operation(summary = "Delete an unused master subject (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping(value = "/{subjectId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> deleteSubject(
            @PathVariable Long schoolId,
            @PathVariable Long subjectId) {
        subjectService.deleteSubject(schoolId, subjectId);
        return ResponseEntity.ok(ApiComResponse.success("Subject deleted successfully", null));
    }
}
