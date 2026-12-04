package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.PublicFacultyDto;
import com.school.schoolMngCore.service.PublicFacultyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public endpoints for displaying active school faculty members on the Home screen and directory.
 * Accessible to Guests and all authenticated roles without exposing sensitive PII.
 */
@Tag(
        name = "Public Faculty",
        description = "Publicly accessible endpoints returning non-sensitive faculty profiles and signed avatar URLs."
)
@RestController
@RequestMapping("/api/schools/{schoolId}/faculty")
@RequiredArgsConstructor
public class PublicFacultyController {

    private static final Logger logger = LoggerFactory.getLogger(PublicFacultyController.class);

    private final PublicFacultyService publicFacultyService;

    @Operation(
            summary = "Get active faculty members for a school",
            description = "Returns public faculty information and signed avatar URLs for enabled teachers in the school. Public endpoint."
    )
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<PublicFacultyDto>>> getSchoolFaculty(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId,
            HttpServletRequest request) {

        logger.info("Fetching public faculty list for schoolId: {}", schoolId);
        String serverBaseUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
        List<PublicFacultyDto> faculty = publicFacultyService.getPublicFacultyBySchool(schoolId, serverBaseUrl);
        return ResponseEntity.ok(ApiComResponse.success("Faculty fetched successfully", faculty));
    }
}
