package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentMarksheetRespDto {

    private Long schoolId;
    private String schoolName;
    private String schoolAddress;
    private Long examId;
    private String examName;
    private ExamType examType;
    private String academicYear;
    private Long examClassId;
    private String className;
    private String section;
    private Long studentId;
    private String studentName;
    private String fatherName;
    private String motherName;
    private String admissionNumber;
    private String rollNumber;
    private LocalDate dateOfBirth;
    private BigDecimal totalMaxMarks;
    private BigDecimal totalObtainedMarks;
    private BigDecimal percentage;
    private String grade;
    private String division;
    private boolean passed;
    private int failedSubjectCount;
    private Integer rankInClass;
    private LocalDateTime publishedAt;
    private List<SubjectMarkResultDto> subjects;
}
