package com.school.schoolMngCore.mapper;

import com.school.schoolMngCore.dto.UserReqDto;
import com.school.schoolMngCore.dto.UserRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface UserMapper {

    /* =========================
       Request DTO → Entity
       ========================= */

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "school", source = "school")
   // @Mapping(target = "role", source = "role")
  //  @Mapping(target = "role", ignore=true)
    @Mapping(target = "enabled", constant = "true")
    User toEntity(UserReqDto dto, School school);


    /* =========================
       Entity → Response DTO
       ========================= */

    @Mapping(target = "schoolId", source = "school.schoolId")
    UserRespDto toResponse(User user);
}
