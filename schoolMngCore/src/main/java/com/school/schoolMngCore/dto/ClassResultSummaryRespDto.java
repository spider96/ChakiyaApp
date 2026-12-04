package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamClassStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassResultSummaryRespDto {

    private Long examClassId;
    private Long examId;
    private String examName;
    private String academicYear;
    private String className;
    private String section;
    private ExamClassStatus status;
    private LocalDateTime publishedAt;
    private int totalStudents;
    private int appearedStudents;
    private int passedStudents;
    private int failedStudents;
    private BigDecimal passPercentage;
    private BigDecimal highestPercentage;
    private BigDecimal averagePercentage;
    private Map<String, Long> gradeDistribution;
    private List<StudentMarksheetRespDto> results;
}
