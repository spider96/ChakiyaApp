package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamStatus;
import com.school.schoolMngCore.enums.ExamType;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamRespDto {

    private Long id;
    private Long schoolId;
    private String name;
    private ExamType examType;
    private String academicYear;
    private LocalDate examDate;
    private LocalDate startDate;
    private LocalDate endDate;
    private String description;
    private ExamStatus status;
    private LocalDateTime publishedAt;
    private String publishedBy;
    private int classCount;
    private int publishedClassCount;
    private List<ExamClassRespDto> classes;
    private LocalDateTime createdAt;
}
