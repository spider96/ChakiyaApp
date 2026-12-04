package com.school.schoolMngCore.controller;

import com.school.schoolMngCore.service.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller for image upload, signed URL generation, and secure image viewing.
 * Supports role-based access for upload and signed URL operations.
 */
@Tag(
        name = "Image Upload & Viewing",
        description = "Endpoints for uploading images, generating secure signed URLs, " +
                "and serving images with signature validation. " +
                "Used for profile photos, class materials, attendance proofs, etc."
)
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth") // If using JWT authentication
public class ImageUploadController {

    private final StorageService storageService;

    @Value("${image.upload.dir}")
    private String uploadDir;

    @Operation(
            summary = "Upload an image file",
            description = "Uploads a single image file (jpg, png, etc.) to the server. " +
                    "Returns the public URL/path of the uploaded image. " +
                    "Only ADMIN and TEACHER roles are allowed to upload."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Image uploaded successfully",
                    content = @Content(schema = @Schema(example = "{\"success\": true, \"imageUrl\": \"/uploads/abc123.jpg\"}"))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid file type, empty file, or upload failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "500", description = "Server error during upload")
    })
    @PreAuthorize("isAuthenticated()")
    @PostMapping(
            value = "/image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, Object>> uploadImage(
            @Parameter(
                    description = "Image file to upload (jpg, png, jpeg allowed)",
                    required = true,
                    content = @Content(mediaType = "multipart/form-data")
            )
            @RequestParam("file") MultipartFile file) {

        try {
            String imageUrl = storageService.uploadImage(file);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("imageUrl", imageUrl);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Image upload failed");
            return ResponseEntity.internalServerError().body(error);
        }
    }

    @Operation(
            summary = "Generate signed URL for secure image access",
            description = "Generates a time-limited signed URL for viewing an image. " +
                    "The URL includes expiration and signature parameters for security."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Signed URL generated successfully",
                    content = @Content(schema = @Schema(example = "{\"url\": \"http://localhost:8080/api/upload/view?file=abc123.jpg&exp=...&sig=...\"}"))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid filename"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Image not found")
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping(
            value = "/signed-url/{fileName}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> getSignedUrl(
            @Parameter(description = "Name of the image file (e.g., abc123.jpg)", required = true)
            @PathVariable String fileName,

            HttpServletRequest request) {

        Map<String, String> params = storageService.generateSignedParams(fileName);

        String url = request.getScheme() + "://" +
                request.getServerName() + ":" +
                request.getServerPort() +
                "/api/upload/view?" +
                "file=" + params.get("file") +
                "&exp=" + params.get("exp") +
                "&sig=" + params.get("sig");

        return ResponseEntity.ok(Map.of("url", url));
    }

    @Operation(
            summary = "View image via signed URL",
            description = "Serves the image file only if the signature, expiration, and file name are valid. " +
                    "Public endpoint — used via signed URLs only."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Image served successfully"),
            @ApiResponse(responseCode = "401", description = "Invalid or expired signature"),
            @ApiResponse(responseCode = "404", description = "Image not found")
    })
    @GetMapping("/view")
    public ResponseEntity<Resource> viewImage(
            @Parameter(description = "File name parameter from signed URL", required = true)
            @RequestParam String file,

            @Parameter(description = "Expiration timestamp from signed URL", required = true)
            @RequestParam long exp,

            @Parameter(description = "Signature from signed URL", required = true)
            @RequestParam String sig) throws IOException {

        // 1. Validate signed URL
        if (!storageService.isValid(file, exp, sig)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 2. Resolve image path
        Path path = Paths.get(uploadDir).resolve(file).normalize();

        if (!Files.exists(path)) {
            return ResponseEntity.notFound().build();
        }

        // 3. Load and serve resource
        Resource resource = new UrlResource(path.toUri());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(Files.probeContentType(path)))
                .body(resource);
    }
}