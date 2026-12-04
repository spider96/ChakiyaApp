package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.SchoolReqDto;
import com.school.schoolMngCore.dto.SchoolRespDto;
import com.school.schoolMngCore.service.SchoolService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing schools in the system.
 * Provides endpoints for creating, retrieving schools by ID or code.
 */
@Tag(
        name = "School Management",
        description = "Endpoints for managing school records (create, list, get by ID/code). " +
                "SysAdmin and Admin roles have elevated permissions."
)
@RestController
@RequestMapping("/api/school")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth") // Remove if not using JWT
public class SchoolController {

    private static final Logger logger = LoggerFactory.getLogger(SchoolController.class);

    private final SchoolService schoolService;

    @Operation(
            summary = "Create a new school",
            description = "Creates a new school entry in the system. " +
                    "Only SYSADMIN and ADMIN roles are allowed to create schools."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "School created successfully",
                    content = @Content(schema = @Schema(implementation = SchoolRespDto.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or validation failed"),
            @ApiResponse(responseCode = "409", description = "School with same code or name already exists"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN')")
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<SchoolRespDto> createSchool(
            @Parameter(description = "School creation payload", required = true)
            @Valid @RequestBody SchoolReqDto schoolReqDto) {

        logger.info("Creating new school: name={}, code={}",
                schoolReqDto.getSchoolName(), schoolReqDto.getCode());

        SchoolRespDto created = schoolService.createSchool(schoolReqDto);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(
            summary = "Get all schools",
            description = "Returns a list of all schools in the system. " +
                    "Only ADMIN role is allowed to view the full list."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "List of schools retrieved successfully",
                    content = @Content(schema = @Schema(implementation = SchoolRespDto.class))
            ),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PreAuthorize("hasAnyRole('ADMIN')")
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<SchoolRespDto>> getAllSchools() {
        logger.info("Fetching all schools");

        List<SchoolRespDto> schools = schoolService.getAllSchools();

        return ResponseEntity.ok(schools);
    }

    @Operation(
            summary = "Get school by ID",
            description = "Retrieves detailed information about a school using its numeric ID."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "School found and returned",
                    content = @Content(schema = @Schema(implementation = SchoolRespDto.class))
            ),
            @ApiResponse(responseCode = "404", description = "School not found with given ID"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SchoolRespDto> getSchoolById(
            @Parameter(description = "Numeric ID of the school", required = true, example = "1")
            @PathVariable Long id) {

        logger.info("Fetching school by ID: {}", id);

        SchoolRespDto school = schoolService.getSchoolById(id);

        return ResponseEntity.ok(school);
    }

    @Operation(
            summary = "Get school by unique code",
            description = "Retrieves school information using its unique code (alternative identifier)."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "School found and returned",
                    content = @Content(schema = @Schema(implementation = SchoolRespDto.class))
            ),
            @ApiResponse(responseCode = "404", description = "School not found with given code"),
            @ApiResponse(responseCode = "400", description = "Invalid code format")
    })
    @GetMapping(value = "/code/{code}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SchoolRespDto> getSchoolByCode(
            @Parameter(description = "Unique code of the school", required = true, example = "SCH001")
            @PathVariable String code) {

        logger.info("Fetching school by code: {}", code);

        SchoolRespDto school = schoolService.getSchoolByCode(code);

        return ResponseEntity.ok(school);
    }
}