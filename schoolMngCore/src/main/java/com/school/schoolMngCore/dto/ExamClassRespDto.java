package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamClassStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamClassRespDto {

    private Long id;
    private Long examId;
    private String examName;
    private Long schoolClassId;
    private String className;
    private String section;
    private String academicYear;
    private ExamClassStatus status;
    private int subjectCount;
    private BigDecimal totalMaxMarks;
    private LocalDateTime publishedAt;
    private String publishedBy;
    private List<ExamSubjectRespDto> subjects;
}
