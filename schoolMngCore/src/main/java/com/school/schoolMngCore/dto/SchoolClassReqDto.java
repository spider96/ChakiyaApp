package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchoolClassReqDto {

    @NotNull
    private Long schoolId;

    @NotBlank
    private String className;

    @NotBlank
    private String section;

    @NotBlank
    private String academicYear;
}
