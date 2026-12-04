package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.PortalResultLookupReqDto;
import com.school.schoolMngCore.dto.PublishedExamOptionDto;
import com.school.schoolMngCore.dto.StudentMarksheetRespDto;
import com.school.schoolMngCore.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Public Results Portal", description = "Public endpoints for Guests/Students/Parents to view published exam results using Admission Number and DOB.")
@RestController
@RequestMapping("/api/schools/{schoolId}/results")
@RequiredArgsConstructor
public class ResultsPortalController {

    private final ExamService examService;

    @Operation(summary = "Get published exams available on the portal")
    @GetMapping(value = "/published", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<PublishedExamOptionDto>>> getPublishedExams(
            @PathVariable Long schoolId) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Published exams fetched successfully",
                examService.getPublishedExams(schoolId)
        ));
    }

    @Operation(summary = "Lookup a student's published marksheet using admission number and date of birth")
    @PostMapping(value = "/lookup", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<StudentMarksheetRespDto>> lookupResult(
            @PathVariable Long schoolId,
            @Valid @RequestBody PortalResultLookupReqDto request) {
        return ResponseEntity.ok(ApiComResponse.success(
                "Result fetched successfully",
                examService.lookupPublishedResult(schoolId, request)
        ));
    }
}
