package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BannerSelectionReqDto {

    @NotNull(message = "Image IDs list is required")
    @Size(max = 3, message = "Maximum 3 banner images can be selected")
    private List<Long> imageIds;
}
