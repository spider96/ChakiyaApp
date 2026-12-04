package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.MarksEntryStatus;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkExamMarksSaveRespDto {

    private int totalProcessed;
    private MarksEntryStatus marksStatus;
    private long enteredCount;
    private long totalStudents;
}
