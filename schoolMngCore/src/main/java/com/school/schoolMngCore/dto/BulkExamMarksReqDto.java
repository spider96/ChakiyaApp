package com.school.schoolMngCore.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkExamMarksReqDto {

    private String action; // DRAFT or SUBMIT

    @NotNull(message = "Entries list is required")
    @Valid
    private List<BulkExamMarksEntryDto> entries;
}
