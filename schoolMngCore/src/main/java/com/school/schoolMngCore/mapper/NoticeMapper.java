package com.school.schoolMngCore.mapper;

import com.school.schoolMngCore.dto.NoticeReqDto;
import com.school.schoolMngCore.dto.NoticeRespDto;
import com.school.schoolMngCore.entity.Notice;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface NoticeMapper {

    /* ================= REQUEST -> ENTITY ================= */

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "school", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Notice toEntity(NoticeReqDto dto);

    /* ================= UPDATE ENTITY ================= */

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "school", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDto(NoticeReqDto dto, @MappingTarget Notice entity);

    /* ================= ENTITY -> RESPONSE ================= */

    @Mapping(source = "school.schoolId", target = "schoolId")
    NoticeRespDto toResponse(Notice notice);
}
