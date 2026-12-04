package com.school.schoolMngCore.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkAttendanceResultDto {

    private int totalProcessed;
    private int createdCount;
    private int updatedCount;
}
