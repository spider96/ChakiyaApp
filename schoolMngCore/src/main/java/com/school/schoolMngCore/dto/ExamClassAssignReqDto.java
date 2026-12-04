package com.school.schoolMngCore.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamClassAssignReqDto {

    @NotEmpty(message = "At least one class must be selected")
    private List<Long> classIds;
}
