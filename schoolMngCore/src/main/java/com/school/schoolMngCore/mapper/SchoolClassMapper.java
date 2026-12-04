package com.school.schoolMngCore.mapper;

import com.school.schoolMngCore.dto.SchoolClassReqDto;
import com.school.schoolMngCore.dto.SchoolClassRespDto;
import com.school.schoolMngCore.entity.SchoolClass;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SchoolClassMapper {

    @Mapping(source = "school.schoolId", target = "schoolId")
    @Mapping(source = "school.schoolName", target = "schoolName")
    SchoolClassRespDto toDto(SchoolClass entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "school", ignore = true) // Set in service
    @Mapping(target = "active", ignore = true) // Default to true in service
    SchoolClass toEntity(SchoolClassReqDto dto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateFromDto(SchoolClassReqDto dto, @MappingTarget SchoolClass entity);
}