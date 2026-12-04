package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.*;

import java.util.List;

public interface ExamService {

    List<ExamRespDto> getExams(Long schoolId, String academicYear, String status);

    ExamRespDto getExamById(Long schoolId, Long examId);

    ExamRespDto createExam(Long schoolId, ExamReqDto request);

    ExamRespDto updateExam(Long schoolId, Long examId, ExamReqDto request);

    void deleteExam(Long schoolId, Long examId);

    ExamRespDto assignClasses(Long schoolId, Long examId, ExamClassAssignReqDto request);

    void removeExamClass(Long schoolId, Long examId, Long examClassId);

    List<ExamSubjectRespDto> getExamClassSubjects(Long schoolId, Long examClassId);

    ExamSubjectRespDto addExamSubject(Long schoolId, Long examClassId, ExamSubjectReqDto request);

    ExamSubjectRespDto updateExamSubject(Long schoolId, Long examSubjectId, ExamSubjectReqDto request);

    void deleteExamSubject(Long schoolId, Long examSubjectId);

    ExamMarksSheetRespDto getMarksSheet(Long schoolId, Long examSubjectId);

    BulkExamMarksSaveRespDto saveBulkMarks(Long schoolId, Long examSubjectId, BulkExamMarksReqDto request, String actor);

    ExamSubjectRespDto reopenSubjectMarks(Long schoolId, Long examSubjectId);

    ExamClassReadinessDto getClassReadiness(Long schoolId, Long examClassId);

    ClassResultSummaryRespDto publishExamClass(Long schoolId, Long examClassId, String actor);

    void unpublishExamClass(Long schoolId, Long examClassId);

    ClassResultSummaryRespDto getClassResults(Long schoolId, Long examClassId);

    List<ExamScheduleItemDto> getExamSchedule(Long schoolId);

    List<PublishedExamOptionDto> getPublishedExams(Long schoolId);

    StudentMarksheetRespDto lookupPublishedResult(Long schoolId, PortalResultLookupReqDto request);
}
