package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentClassReqDto {

    @NotNull
    private Long studentId;

    @NotNull
    private Long schoolClassId;

    @NotBlank
    private String rollNumber;

}
