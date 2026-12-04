package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NoticeReqDto {

    private Long schoolId;

    @NotBlank(message = "Notice title is required")
    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;

    @Size(max = 300, message = "Short description must not exceed 300 characters")
    private String shortDescription;

    @NotBlank(message = "Notice description is required")
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private LocalDate validTill;
}
