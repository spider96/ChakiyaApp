package com.school.schoolMngCore.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "gallery_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GalleryImage extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(nullable = false)
    private String fileName;

    @Column(length = 150)
    private String title;

    @Builder.Default
    @Column(nullable = false)
    private boolean banner = false;

    private Integer bannerOrder;

    private String uploadedBy;
}
