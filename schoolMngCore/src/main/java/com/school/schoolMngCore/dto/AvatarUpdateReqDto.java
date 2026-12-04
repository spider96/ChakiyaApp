package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvatarUpdateReqDto {

    @NotBlank(message = "Image URL is required")
    private String imageUrl;
}
