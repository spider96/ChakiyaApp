package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.dto.BannerSelectionReqDto;
import com.school.schoolMngCore.dto.GalleryImageCreateReqDto;
import com.school.schoolMngCore.dto.GalleryImageRespDto;
import com.school.schoolMngCore.service.GalleryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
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

import java.util.List;

/**
 * REST API for managing school gallery images and selecting up to 3 active Home banner images.
 * Public GET endpoints expose gallery & banner images with signed viewing URLs;
 * upload, banner selection, and deletion require ROLE_ADMIN.
 */
@Tag(
        name = "Gallery & Banner Management",
        description = "Endpoints for school gallery images and selecting up to 3 banner images for the Home slideshow."
)
@RestController
@RequestMapping("/api/schools/{schoolId}/gallery")
@RequiredArgsConstructor
public class GalleryController {

    private static final Logger logger = LoggerFactory.getLogger(GalleryController.class);

    private final GalleryService galleryService;

    @Operation(
            summary = "Get all gallery images for a school",
            description = "Public endpoint returning all gallery images with signed view URLs, newest first."
    )
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<GalleryImageRespDto>>> getGalleryImages(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId,
            HttpServletRequest request) {
        logger.info("Fetching gallery images for schoolId: {}", schoolId);
        List<GalleryImageRespDto> images = galleryService.getGalleryImages(schoolId, extractBaseUrl(request));
        return ResponseEntity.ok(ApiComResponse.success("Gallery images fetched successfully", images));
    }

    @Operation(
            summary = "Get active banner images for a school",
            description = "Public endpoint returning up to 3 active banner images ordered by bannerOrder."
    )
    @GetMapping(value = "/banners", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<GalleryImageRespDto>>> getBannerImages(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId,
            HttpServletRequest request) {
        logger.info("Fetching banner images for schoolId: {}", schoolId);
        List<GalleryImageRespDto> banners = galleryService.getBannerImages(schoolId, extractBaseUrl(request));
        return ResponseEntity.ok(ApiComResponse.success("Banner images fetched successfully", banners));
    }

    @Operation(
            summary = "Add an uploaded image to the school gallery",
            description = "Registers an uploaded image filename in the school's gallery. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<GalleryImageRespDto>> addGalleryImage(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId,
            @Valid @RequestBody GalleryImageCreateReqDto req,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {
        String actor = userDetails != null ? userDetails.getUsername() : "admin";
        GalleryImageRespDto created = galleryService.addGalleryImage(schoolId, req, actor, extractBaseUrl(request));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiComResponse.success("Gallery image added successfully", created));
    }

    @Operation(
            summary = "Update active banner images (up to 3) from gallery",
            description = "Replaces the active Home banner images with up to 3 selected gallery image IDs. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(value = "/banners", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<List<GalleryImageRespDto>>> updateBanners(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId,
            @Valid @RequestBody BannerSelectionReqDto req,
            HttpServletRequest request) {
        List<GalleryImageRespDto> updated = galleryService.updateBanners(schoolId, req, extractBaseUrl(request));
        return ResponseEntity.ok(ApiComResponse.success("Banner images updated successfully", updated));
    }

    @Operation(
            summary = "Delete an image from the school gallery",
            description = "Deletes a gallery image record and removes its stored file. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping(value = "/{imageId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiComResponse<Void>> deleteGalleryImage(
            @Parameter(description = "ID of the school", required = true, example = "2")
            @PathVariable Long schoolId,
            @Parameter(description = "ID of the gallery image", required = true, example = "1")
            @PathVariable Long imageId) {
        galleryService.deleteGalleryImage(schoolId, imageId);
        return ResponseEntity.ok(ApiComResponse.success("Gallery image deleted successfully", null));
    }

    private String extractBaseUrl(HttpServletRequest request) {
        return request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
    }
}
