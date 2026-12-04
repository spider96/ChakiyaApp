package com.school.schoolMngCore.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class NoticeRespDto {

    private Long id;
    private Long schoolId;
    private String title;
    private String shortDescription;
    private String description;
    private LocalDate validTill;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
