package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.*;
import com.school.schoolMngCore.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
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

@Tag(name = "Exam Management", description = "Exam creation, class & subject assignment, teacher marks entry, and result publishing.")
@RestController
@RequestMapping("/api/schools/{schoolId}/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @Operation(summary = "List exams for a school")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<ExamRespDto>>> getExams(
            @PathVariable Long schoolId,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Exams fetched successfully",
                examService.getExams(schoolId, academicYear, status)
        ));
    }

    @Operation(summary = "Get exam details including assigned classes and subjects")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping(value = "/{examId:[0-9]+}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamRespDto>> getExamById(
            @PathVariable Long schoolId,
            @PathVariable Long examId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Exam fetched successfully",
                examService.getExamById(schoolId, examId)
        ));
    }

    @Operation(summary = "Public exam schedule (scheduled & published exams)")
    @GetMapping(value = "/schedule", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<ExamScheduleItemDto>>> getExamSchedule(
            @PathVariable Long schoolId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Exam schedule fetched successfully",
                examService.getExamSchedule(schoolId)
        ));
    }

    @Operation(summary = "Create a new exam (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamRespDto>> createExam(
            @PathVariable Long schoolId,
            @Valid @RequestBody ExamReqDto request) {
        ExamRespDto created = examService.createExam(schoolId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiComResponse.success("Exam created successfully", created));
    }

    @Operation(summary = "Update an exam (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping(value = "/{examId:[0-9]+}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamRespDto>> updateExam(
            @PathVariable Long schoolId,
            @PathVariable Long examId,
            @Valid @RequestBody ExamReqDto request) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Exam updated successfully",
                examService.updateExam(schoolId, examId, request)
        ));
    }

    @Operation(summary = "Delete an exam (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping(value = "/{examId:[0-9]+}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> deleteExam(
            @PathVariable Long schoolId,
            @PathVariable Long examId) {
        examService.deleteExam(schoolId, examId);
        return ResponseEntity.ok(ApiComResponse.success("Exam deleted successfully", null));
    }

    @Operation(summary = "Assign classes to an exam (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping(value = "/{examId:[0-9]+}/classes", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamRespDto>> assignClasses(
            @PathVariable Long schoolId,
            @PathVariable Long examId,
            @Valid @RequestBody ExamClassAssignReqDto request) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Classes assigned to exam successfully",
                examService.assignClasses(schoolId, examId, request)
        ));
    }

    @Operation(summary = "Remove a class from an exam (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping(value = "/{examId:[0-9]+}/classes/{examClassId:[0-9]+}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> removeExamClass(
            @PathVariable Long schoolId,
            @PathVariable Long examId,
            @PathVariable Long examClassId) {
        examService.removeExamClass(schoolId, examId, examClassId);
        return ResponseEntity.ok(ApiComResponse.success("Class removed from exam successfully", null));
    }

    @Operation(summary = "List subjects configured for an assigned exam class")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping(value = "/classes/{examClassId:[0-9]+}/subjects", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<ExamSubjectRespDto>>> getExamClassSubjects(
            @PathVariable Long schoolId,
            @PathVariable Long examClassId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Exam subjects fetched successfully",
                examService.getExamClassSubjects(schoolId, examClassId)
        ));
    }

    @Operation(summary = "Assign a master subject with theory/practical marks to a class exam (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping(value = "/classes/{examClassId:[0-9]+}/subjects", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamSubjectRespDto>> addExamSubject(
            @PathVariable Long schoolId,
            @PathVariable Long examClassId,
            @Valid @RequestBody ExamSubjectReqDto request) {
        ExamSubjectRespDto created = examService.addExamSubject(schoolId, examClassId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiComResponse.success("Subject added to class exam successfully", created));
    }

    @Operation(summary = "Update an exam subject's marks configuration or schedule (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping(value = "/subjects/{examSubjectId:[0-9]+}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamSubjectRespDto>> updateExamSubject(
            @PathVariable Long schoolId,
            @PathVariable Long examSubjectId,
            @Valid @RequestBody ExamSubjectReqDto request) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Exam subject updated successfully",
                examService.updateExamSubject(schoolId, examSubjectId, request)
        ));
    }

    @Operation(summary = "Remove a subject from a class exam (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping(value = "/subjects/{examSubjectId:[0-9]+}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> deleteExamSubject(
            @PathVariable Long schoolId,
            @PathVariable Long examSubjectId) {
        examService.deleteExamSubject(schoolId, examSubjectId);
        return ResponseEntity.ok(ApiComResponse.success("Exam subject removed successfully", null));
    }

    @Operation(summary = "Load student marks sheet for a subject (Any Teacher or Admin)")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping(value = "/subjects/{examSubjectId:[0-9]+}/marks-sheet", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamMarksSheetRespDto>> getMarksSheet(
            @PathVariable Long schoolId,
            @PathVariable Long examSubjectId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Marks sheet fetched successfully",
                examService.getMarksSheet(schoolId, examSubjectId)
        ));
    }

    @Operation(summary = "Bulk save or submit theory and practical marks (Any Teacher or Admin)")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping(value = "/subjects/{examSubjectId:[0-9]+}/marks/bulk", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<BulkExamMarksSaveRespDto>> saveBulkMarks(
            @PathVariable Long schoolId,
            @PathVariable Long examSubjectId,
            @Valid @RequestBody BulkExamMarksReqDto request,
            @AuthenticationPrincipal UserDetails userDetails) {
        String actor = userDetails != null ? userDetails.getUsername() : "system";
        return ResponseEntity.ok(ApiComResponse.success(
                "Marks saved successfully",
                examService.saveBulkMarks(schoolId, examSubjectId, request, actor)
        ));
    }

    @Operation(summary = "Reopen submitted/locked subject marks for correction (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping(value = "/subjects/{examSubjectId:[0-9]+}/reopen", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamSubjectRespDto>> reopenSubjectMarks(
            @PathVariable Long schoolId,
            @PathVariable Long examSubjectId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Subject marks reopened for editing",
                examService.reopenSubjectMarks(schoolId, examSubjectId)
        ));
    }

    @Operation(summary = "Check publish readiness for an exam class (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping(value = "/classes/{examClassId:[0-9]+}/readiness", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ExamClassReadinessDto>> getClassReadiness(
            @PathVariable Long schoolId,
            @PathVariable Long examClassId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Class readiness evaluated",
                examService.getClassReadiness(schoolId, examClassId)
        ));
    }

    @Operation(summary = "Publish exam results for a class to the portal (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping(value = "/classes/{examClassId:[0-9]+}/publish", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ClassResultSummaryRespDto>> publishExamClass(
            @PathVariable Long schoolId,
            @PathVariable Long examClassId,
            @AuthenticationPrincipal UserDetails userDetails) {
        String actor = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(ApiComResponse.success(
                "Class exam results published to portal",
                examService.publishExamClass(schoolId, examClassId, actor)
        ));
    }

    @Operation(summary = "Unpublish exam results for a class (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping(value = "/classes/{examClassId:[0-9]+}/unpublish", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> unpublishExamClass(
            @PathVariable Long schoolId,
            @PathVariable Long examClassId) {
        examService.unpublishExamClass(schoolId, examClassId);
        return ResponseEntity.ok(ApiComResponse.success("Class exam results unpublished", null));
    }

    @Operation(summary = "Get class result gazette and analytics (Admin & Teacher)")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping(value = "/classes/{examClassId:[0-9]+}/results", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<ClassResultSummaryRespDto>> getClassResults(
            @PathVariable Long schoolId,
            @PathVariable Long examClassId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Class exam results fetched successfully",
                examService.getClassResults(schoolId, examClassId)
        ));
    }
}
