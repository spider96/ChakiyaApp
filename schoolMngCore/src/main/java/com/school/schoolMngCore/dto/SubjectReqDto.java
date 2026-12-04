package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectReqDto {

    @NotBlank(message = "Subject name is required")
    @Size(max = 100, message = "Subject name must not exceed 100 characters")
    private String name;

    @Size(max = 30, message = "Subject code must not exceed 30 characters")
    private String code;

    @Size(max = 250, message = "Description must not exceed 250 characters")
    private String description;

    private Boolean active;
}
