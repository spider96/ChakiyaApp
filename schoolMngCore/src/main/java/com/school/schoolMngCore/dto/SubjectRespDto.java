package com.school.schoolMngCore.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectRespDto {

    private Long id;
    private Long schoolId;
    private String name;
    private String code;
    private String description;
    private boolean active;
    private LocalDateTime createdAt;
}
