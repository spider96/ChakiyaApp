package com.school.schoolMngCore.mapper;

import com.school.schoolMngCore.dto.AttendanceDto;
import com.school.schoolMngCore.dto.AttendanceReqDto;
import com.school.schoolMngCore.entity.Attendance;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AttendanceMapper {

    // ─── To DTO ───────────────────────────────────────

    @Mapping(source = "studentClass.id", target = "studentClassId")
    @Mapping(source = "studentClass.student.id", target = "studentId")
    @Mapping(source = "studentClass.student.name", target = "studentName")
    @Mapping(source = "studentClass.rollNumber", target = "rollNumber")
    @Mapping(source = "studentClass.schoolClass.id", target = "schoolClassId")
    @Mapping(source = "studentClass.schoolClass.className", target = "className")
    @Mapping(source = "studentClass.schoolClass.section", target = "section")
    AttendanceDto toDto(Attendance attendance);

    // ─── To Entity ────────────────────────────────────

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "studentClass", ignore = true) // Set in service
    Attendance toEntity(AttendanceReqDto dto);

    // ─── Update (partial) ─────────────────────────────

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateFromDto(AttendanceReqDto dto, @MappingTarget Attendance entity);
}