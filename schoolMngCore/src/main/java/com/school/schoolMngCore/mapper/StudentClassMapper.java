package com.school.schoolMngCore.mapper;

import com.school.schoolMngCore.dto.StudentClassReqDto;
import com.school.schoolMngCore.dto.StudentClassRespDto;
import com.school.schoolMngCore.entity.StudentClass;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;



@Mapper(componentModel = "spring")
public interface StudentClassMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "student", ignore = true)
    @Mapping(target = "schoolClass", ignore = true)
    @Mapping(target = "active", constant = "true")
    StudentClass toEntity(StudentClassReqDto request);

    @Mapping(source = "student.id", target = "studentId")
    @Mapping(source = "student.name", target = "studentName")
    @Mapping(source = "schoolClass.id", target = "schoolClassId")
    @Mapping(source = "schoolClass.className", target = "className")
    @Mapping(source = "schoolClass.section", target = "section")
    @Mapping(source = "schoolClass.academicYear", target = "academicYear")
    StudentClassRespDto toResponse(StudentClass entity);
}

