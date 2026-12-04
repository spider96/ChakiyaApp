package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamClassStatus;
import com.school.schoolMngCore.enums.MarksEntryStatus;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamMarksSheetRespDto {

    private Long examId;
    private String examName;
    private Long examClassId;
    private String className;
    private String section;
    private String academicYear;
    private ExamClassStatus examClassStatus;
    private Long examSubjectId;
    private String subjectName;
    private String subjectCode;
    private BigDecimal theoryMaxMarks;
    private BigDecimal practicalMaxMarks;
    private BigDecimal maxMarks;
    private BigDecimal passingMarks;
    private BigDecimal theoryPassingMarks;
    private BigDecimal practicalPassingMarks;
    private MarksEntryStatus marksStatus;
    private List<ExamMarksSheetItemDto> students;
}
