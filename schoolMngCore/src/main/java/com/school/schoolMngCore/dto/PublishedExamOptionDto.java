package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.ExamType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PublishedExamOptionDto {

    private Long examId;
    private String examName;
    private ExamType examType;
    private String academicYear;
    private LocalDateTime publishedAt;
    private List<PublishedClassOptionDto> publishedClasses;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PublishedClassOptionDto {
        private Long examClassId;
        private Long schoolClassId;
        private String className;
        private String section;
    }
}
