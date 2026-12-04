package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GalleryImageCreateReqDto {

    @NotBlank(message = "File name is required")
    private String fileName;

    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;
}
