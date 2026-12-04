package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.BannerSelectionReqDto;
import com.school.schoolMngCore.dto.GalleryImageCreateReqDto;
import com.school.schoolMngCore.dto.GalleryImageRespDto;
import com.school.schoolMngCore.entity.GalleryImage;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.repository.GalleryImageRepository;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.service.GalleryService;
import com.school.schoolMngCore.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GalleryServiceImpl implements GalleryService {

    private static final Logger logger = LoggerFactory.getLogger(GalleryServiceImpl.class);
    private static final int MAX_BANNER_IMAGES = 3;

    private final GalleryImageRepository galleryImageRepository;
    private final SchoolRepository schoolRepository;
    private final StorageService storageService;

    @Override
    @Transactional(readOnly = true)
    public List<GalleryImageRespDto> getGalleryImages(Long schoolId, String serverBaseUrl) {
        ensureSchoolExists(schoolId);
        return galleryImageRepository.findBySchoolSchoolIdOrderByCreatedAtDescIdDesc(schoolId)
                .stream()
                .map(image -> toDto(image, serverBaseUrl))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<GalleryImageRespDto> getBannerImages(Long schoolId, String serverBaseUrl) {
        ensureSchoolExists(schoolId);
        return galleryImageRepository.findBySchoolSchoolIdAndBannerTrueOrderByBannerOrderAscIdAsc(schoolId)
                .stream()
                .limit(MAX_BANNER_IMAGES)
                .map(image -> toDto(image, serverBaseUrl))
                .toList();
    }

    @Override
    @Transactional
    public GalleryImageRespDto addGalleryImage(Long schoolId, GalleryImageCreateReqDto request, String actor, String serverBaseUrl) {
        School school = schoolRepository.findBySchoolId(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School not found with ID: " + schoolId));

        String sanitizedFileName = sanitizeFileName(request.getFileName());
        String cleanTitle = StringUtils.hasText(request.getTitle()) ? request.getTitle().trim() : null;

        GalleryImage entity = GalleryImage.builder()
                .school(school)
                .fileName(sanitizedFileName)
                .title(cleanTitle)
                .banner(false)
                .bannerOrder(null)
                .uploadedBy(actor)
                .build();

        GalleryImage saved = galleryImageRepository.save(entity);
        logger.info("Added gallery image id={} fileName={} for schoolId={}", saved.getId(), sanitizedFileName, schoolId);
        return toDto(saved, serverBaseUrl);
    }

    @Override
    @Transactional
    public List<GalleryImageRespDto> updateBanners(Long schoolId, BannerSelectionReqDto request, String serverBaseUrl) {
        ensureSchoolExists(schoolId);

        List<Long> imageIds = request.getImageIds();
        if (imageIds == null) {
            throw new BadRequestException("Image IDs list is required");
        }
        if (imageIds.size() > MAX_BANNER_IMAGES) {
            throw new BadRequestException("Maximum " + MAX_BANNER_IMAGES + " banner images can be selected");
        }

        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : imageIds) {
            if (id == null) {
                throw new BadRequestException("Banner image ID cannot be null");
            }
            if (!uniqueIds.add(id)) {
                throw new BadRequestException("Duplicate image ID in banner selection: " + id);
            }
        }

        List<GalleryImage> currentBanners = galleryImageRepository
                .findBySchoolSchoolIdAndBannerTrueOrderByBannerOrderAscIdAsc(schoolId);
        for (GalleryImage existing : currentBanners) {
            existing.setBanner(false);
            existing.setBannerOrder(null);
        }
        if (!currentBanners.isEmpty()) {
            galleryImageRepository.saveAll(currentBanners);
        }

        if (imageIds.isEmpty()) {
            logger.info("Cleared all banner images for schoolId={}", schoolId);
            return List.of();
        }

        List<GalleryImage> selectedImages = galleryImageRepository.findAllByIdInAndSchoolSchoolId(imageIds, schoolId);
        if (selectedImages.size() != imageIds.size()) {
            throw new BadRequestException("One or more selected images do not belong to school ID: " + schoolId);
        }

        Map<Long, GalleryImage> byId = selectedImages.stream()
                .collect(Collectors.toMap(GalleryImage::getId, Function.identity()));

        List<GalleryImage> orderedBanners = new ArrayList<>(imageIds.size());
        for (int i = 0; i < imageIds.size(); i++) {
            GalleryImage image = byId.get(imageIds.get(i));
            image.setBanner(true);
            image.setBannerOrder(i + 1);
            orderedBanners.add(image);
        }

        galleryImageRepository.saveAll(orderedBanners);
        logger.info("Updated {} banner images for schoolId={}", orderedBanners.size(), schoolId);

        return orderedBanners.stream()
                .map(image -> toDto(image, serverBaseUrl))
                .toList();
    }

    @Override
    @Transactional
    public void deleteGalleryImage(Long schoolId, Long imageId) {
        GalleryImage image = galleryImageRepository.findByIdAndSchoolSchoolId(imageId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Gallery image not found with ID: " + imageId));

        String fileName = image.getFileName();
        boolean wasBanner = image.isBanner();

        galleryImageRepository.delete(image);
        galleryImageRepository.flush();

        if (wasBanner) {
            List<GalleryImage> remainingBanners = galleryImageRepository
                    .findBySchoolSchoolIdAndBannerTrueOrderByBannerOrderAscIdAsc(schoolId);
            for (int i = 0; i < remainingBanners.size(); i++) {
                remainingBanners.get(i).setBannerOrder(i + 1);
            }
            if (!remainingBanners.isEmpty()) {
                galleryImageRepository.saveAll(remainingBanners);
            }
        }

        try {
            storageService.deleteImage(fileName);
        } catch (IOException | IllegalArgumentException ex) {
            logger.warn("Could not delete stored image file {} for gallery id {}: {}", fileName, imageId, ex.getMessage());
        }

        logger.info("Deleted gallery image id={} from schoolId={}", imageId, schoolId);
    }

    private void ensureSchoolExists(Long schoolId) {
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }
    }

    private String sanitizeFileName(String rawFileName) {
        if (!StringUtils.hasText(rawFileName)) {
            throw new BadRequestException("File name is required");
        }
        String trimmed = rawFileName.trim();
        if (trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
            throw new BadRequestException("Invalid file name");
        }
        return trimmed;
    }

    private GalleryImageRespDto toDto(GalleryImage image, String serverBaseUrl) {
        return GalleryImageRespDto.builder()
                .id(image.getId())
                .schoolId(image.getSchool().getSchoolId())
                .fileName(image.getFileName())
                .imageUrl(buildSignedPhotoUrl(image.getFileName(), serverBaseUrl))
                .title(image.getTitle())
                .banner(image.isBanner())
                .bannerOrder(image.getBannerOrder())
                .uploadedBy(image.getUploadedBy())
                .createdAt(image.getCreatedAt())
                .build();
    }

    private String buildSignedPhotoUrl(String rawFileName, String serverBaseUrl) {
        if (!StringUtils.hasText(rawFileName)) {
            return null;
        }
        String trimmed = rawFileName.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        Map<String, String> params = storageService.generateSignedParams(trimmed);
        String prefix = StringUtils.hasText(serverBaseUrl) ? serverBaseUrl : "";
        return prefix + "/api/upload/view?" +
                "file=" + params.get("file") +
                "&exp=" + params.get("exp") +
                "&sig=" + params.get("sig");
    }
}
