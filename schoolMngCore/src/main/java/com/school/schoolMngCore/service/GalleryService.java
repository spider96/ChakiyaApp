package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.BannerSelectionReqDto;
import com.school.schoolMngCore.dto.GalleryImageCreateReqDto;
import com.school.schoolMngCore.dto.GalleryImageRespDto;

import java.util.List;

public interface GalleryService {

    List<GalleryImageRespDto> getGalleryImages(Long schoolId, String serverBaseUrl);

    List<GalleryImageRespDto> getBannerImages(Long schoolId, String serverBaseUrl);

    GalleryImageRespDto addGalleryImage(Long schoolId, GalleryImageCreateReqDto request, String actor, String serverBaseUrl);

    List<GalleryImageRespDto> updateBanners(Long schoolId, BannerSelectionReqDto request, String serverBaseUrl);

    void deleteGalleryImage(Long schoolId, Long imageId);
}
