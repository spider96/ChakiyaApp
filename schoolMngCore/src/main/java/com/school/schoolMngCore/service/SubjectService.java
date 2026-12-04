package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.SubjectReqDto;
import com.school.schoolMngCore.dto.SubjectRespDto;

import java.util.List;

public interface SubjectService {

    List<SubjectRespDto> getSubjects(Long schoolId, boolean activeOnly);

    SubjectRespDto createSubject(Long schoolId, SubjectReqDto request);

    SubjectRespDto updateSubject(Long schoolId, Long subjectId, SubjectReqDto request);

    SubjectRespDto toggleSubjectActive(Long schoolId, Long subjectId);

    void deleteSubject(Long schoolId, Long subjectId);
}
