package com.school.schoolMngCore.mapper;

import com.school.schoolMngCore.dto.SchoolRespDto;
import com.school.schoolMngCore.dto.StudentReqDto;
import com.school.schoolMngCore.dto.StudentRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.Student;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;


@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface StudentMapper {

    /* =====================================================
       CREATE REQUEST  → ENTITY
       ===================================================== */

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "school", source = "school")
    @Mapping(target = "active", constant = "true")
  //  @Mapping(target = "isAadhar" ,consent = "true")
 //   @Mapping(target = "createdAt", ignore = true)
 //   @Mapping(target = "updatedAt", ignore = true)
    Student toEntity(StudentReqDto request, School school);


    /* =====================================================
       ENTITY → RESPONSE
       ===================================================== */

    @Mapping(target = "schoolId", source = "school.schoolId")
    @Mapping(target = "schoolName", source = "school.schoolName")
    StudentRespDto toResponse(Student student);
}
