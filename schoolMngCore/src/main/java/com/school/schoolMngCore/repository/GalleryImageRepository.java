package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.GalleryImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GalleryImageRepository extends JpaRepository<GalleryImage, Long> {

    List<GalleryImage> findBySchoolSchoolIdOrderByCreatedAtDescIdDesc(Long schoolId);

    List<GalleryImage> findBySchoolSchoolIdAndBannerTrueOrderByBannerOrderAscIdAsc(Long schoolId);

    Optional<GalleryImage> findByIdAndSchoolSchoolId(Long id, Long schoolId);

    List<GalleryImage> findAllByIdInAndSchoolSchoolId(List<Long> ids, Long schoolId);
}
