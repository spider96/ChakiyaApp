package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.PublicFacultyDto;

import java.util.List;

public interface PublicFacultyService {

    List<PublicFacultyDto> getPublicFacultyBySchool(Long schoolId, String serverBaseUrl);
}
