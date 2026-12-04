package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.BannerSelectionReqDto;
import com.school.schoolMngCore.dto.GalleryImageCreateReqDto;
import com.school.schoolMngCore.dto.GalleryImageRespDto;
import com.school.schoolMngCore.entity.GalleryImage;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.repository.GalleryImageRepository;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.service.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GalleryServiceImplTest {

    @Mock
    private GalleryImageRepository galleryImageRepository;

    @Mock
    private SchoolRepository schoolRepository;

    @Mock
    private StorageService storageService;

    private GalleryServiceImpl galleryService;

    @BeforeEach
    void setUp() {
        galleryService = new GalleryServiceImpl(galleryImageRepository, schoolRepository, storageService);
    }

    @Test
    void addGalleryImage_savesImageAndReturnsSignedUrl() {
        School school = School.builder().schoolId(2L).schoolName("UHS Chakiya").build();
        when(schoolRepository.findBySchoolId(2L)).thenReturn(Optional.of(school));
        when(storageService.generateSignedParams("abc.jpg")).thenReturn(Map.of(
                "file", "abc.jpg",
                "exp", "9999999999",
                "sig", "testsig"
        ));
        when(galleryImageRepository.save(any(GalleryImage.class))).thenAnswer(inv -> {
            GalleryImage img = inv.getArgument(0);
            img.setId(10L);
            return img;
        });

        GalleryImageCreateReqDto req = GalleryImageCreateReqDto.builder()
                .fileName("abc.jpg")
                .title("Annual Day")
                .build();

        GalleryImageRespDto resp = galleryService.addGalleryImage(2L, req, "admin1", "http://localhost:8080");

        assertEquals(10L, resp.getId());
        assertEquals(2L, resp.getSchoolId());
        assertEquals("abc.jpg", resp.getFileName());
        assertEquals("Annual Day", resp.getTitle());
        assertFalse(resp.isBanner());
        assertTrue(resp.getImageUrl().contains("/api/upload/view?file=abc.jpg"));
    }

    @Test
    void addGalleryImage_rejectsPathTraversal() {
        School school = School.builder().schoolId(2L).build();
        when(schoolRepository.findBySchoolId(2L)).thenReturn(Optional.of(school));

        GalleryImageCreateReqDto req = GalleryImageCreateReqDto.builder()
                .fileName("../secret.jpg")
                .build();

        assertThrows(BadRequestException.class,
                () -> galleryService.addGalleryImage(2L, req, "admin1", "http://localhost:8080"));
    }

    @Test
    void updateBanners_setsOrderUpToThreeAndClearsPrevious() {
        School school = School.builder().schoolId(2L).build();
        GalleryImage oldBanner = GalleryImage.builder().id(1L).school(school).fileName("old.jpg").banner(true).bannerOrder(1).build();
        GalleryImage img2 = GalleryImage.builder().id(2L).school(school).fileName("two.jpg").banner(false).build();
        GalleryImage img3 = GalleryImage.builder().id(3L).school(school).fileName("three.jpg").banner(false).build();
        GalleryImage img4 = GalleryImage.builder().id(4L).school(school).fileName("four.jpg").banner(false).build();

        when(schoolRepository.existsBySchoolId(2L)).thenReturn(true);
        when(galleryImageRepository.findBySchoolSchoolIdAndBannerTrueOrderByBannerOrderAscIdAsc(2L))
                .thenReturn(List.of(oldBanner));
        when(galleryImageRepository.findAllByIdInAndSchoolSchoolId(List.of(4L, 2L, 3L), 2L))
                .thenReturn(List.of(img2, img3, img4));
        when(storageService.generateSignedParams(anyString())).thenAnswer(inv -> Map.of(
                "file", inv.getArgument(0),
                "exp", "9999999999",
                "sig", "sig"
        ));

        List<GalleryImageRespDto> result = galleryService.updateBanners(
                2L,
                BannerSelectionReqDto.builder().imageIds(List.of(4L, 2L, 3L)).build(),
                "http://localhost:8080"
        );

        assertFalse(oldBanner.isBanner());
        assertNull(oldBanner.getBannerOrder());
        assertEquals(3, result.size());
        assertEquals(4L, result.get(0).getId());
        assertEquals(1, result.get(0).getBannerOrder());
        assertEquals(2L, result.get(1).getId());
        assertEquals(2, result.get(1).getBannerOrder());
        assertEquals(3L, result.get(2).getId());
        assertEquals(3, result.get(2).getBannerOrder());
    }

    @Test
    void updateBanners_rejectsMoreThanThreeOrDuplicates() {
        when(schoolRepository.existsBySchoolId(2L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> galleryService.updateBanners(
                2L,
                BannerSelectionReqDto.builder().imageIds(List.of(1L, 2L, 3L, 4L)).build(),
                "http://localhost:8080"
        ));

        assertThrows(BadRequestException.class, () -> galleryService.updateBanners(
                2L,
                BannerSelectionReqDto.builder().imageIds(List.of(1L, 1L)).build(),
                "http://localhost:8080"
        ));
    }

    @Test
    void deleteGalleryImage_reindexesRemainingBannersAndDeletesFile() throws Exception {
        School school = School.builder().schoolId(2L).build();
        GalleryImage target = GalleryImage.builder().id(10L).school(school).fileName("b1.jpg").banner(true).bannerOrder(1).build();
        GalleryImage remaining = GalleryImage.builder().id(11L).school(school).fileName("b2.jpg").banner(true).bannerOrder(2).build();

        when(galleryImageRepository.findByIdAndSchoolSchoolId(10L, 2L)).thenReturn(Optional.of(target));
        when(galleryImageRepository.findBySchoolSchoolIdAndBannerTrueOrderByBannerOrderAscIdAsc(2L))
                .thenReturn(List.of(remaining));

        galleryService.deleteGalleryImage(2L, 10L);

        verify(galleryImageRepository).delete(target);
        assertEquals(1, remaining.getBannerOrder());
        verify(galleryImageRepository).saveAll(List.of(remaining));
        verify(storageService).deleteImage("b1.jpg");
    }
}
