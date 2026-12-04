package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.SchoolClassReqDto;
import com.school.schoolMngCore.dto.SchoolClassRespDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface SchoolClassService {

    SchoolClassRespDto createClass(Long schoolId, SchoolClassReqDto dto);

    SchoolClassRespDto updateClass(Long classId, SchoolClassReqDto dto);

    SchoolClassRespDto getById(Long classId);

    Page<SchoolClassRespDto> getAllClassesBySchool(Long schoolId, Pageable pageable);

    List<SchoolClassRespDto> getActiveClasses(Long schoolId);

    void deactivateClass(Long classId);

    void activateClass(Long classId);

    void deleteClass(Long classId);
}