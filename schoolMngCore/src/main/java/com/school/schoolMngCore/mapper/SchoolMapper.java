package com.school.schoolMngCore.mapper;


import com.school.schoolMngCore.dto.SchoolReqDto;
import com.school.schoolMngCore.dto.SchoolRespDto;
import com.school.schoolMngCore.entity.School;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SchoolMapper {

    @Mapping(source = "schoolId", target = "schoolId")
    SchoolRespDto toResponse(School school);

    @Mapping(target = "schoolId", ignore = true)
    School toEntity(SchoolReqDto request);
}
