package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamClassStatus;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamClassReadinessDto {

    private Long examClassId;
    private Long examId;
    private String examName;
    private String className;
    private String section;
    private String academicYear;
    private ExamClassStatus status;
    private long totalStudents;
    private boolean readyToPublish;
    private List<String> blockingReasons;
    private List<ExamSubjectRespDto> subjects;
}
