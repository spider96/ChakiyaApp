package com.school.schoolMngCore.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GalleryImageRespDto {

    private Long id;
    private Long schoolId;
    private String fileName;
    private String imageUrl;
    private String title;
    private boolean banner;
    private Integer bannerOrder;
    private String uploadedBy;
    private LocalDateTime createdAt;
}
