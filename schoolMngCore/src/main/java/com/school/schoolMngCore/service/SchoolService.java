package com.school.schoolMngCore.service;



import com.school.schoolMngCore.dto.SchoolReqDto;
import com.school.schoolMngCore.dto.SchoolRespDto;

import java.util.List;

public interface SchoolService {

    SchoolRespDto createSchool(SchoolReqDto request);

    SchoolRespDto getSchoolById(Long id);

    SchoolRespDto getSchoolByCode(String code);

    List<SchoolRespDto> getAllSchools();
}
