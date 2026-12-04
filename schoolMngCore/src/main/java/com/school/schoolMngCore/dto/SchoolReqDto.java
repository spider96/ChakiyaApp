package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SchoolReqDto {

    @NotBlank
    private String schoolName;

    @NotBlank
    private String code; // unique per school

    private String affiliation;

    private String address;
    private String contactEmail;
    private String contactPhone;
}
