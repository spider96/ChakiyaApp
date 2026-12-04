package com.school.schoolMngCore.mapper;

import com.school.schoolMngCore.dto.UserProfileReqDto;
import com.school.schoolMngCore.dto.UserProfileRespDetailsDto;
import com.school.schoolMngCore.dto.UserProfileRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.entity.UserProfile;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserProfileMapper {

    // ─── Create ───────────────────────────────────────

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", source = "userId")
    @Mapping(target = "school", source = "schoolId")
    UserProfile toEntity(
            UserProfileReqDto dto,
            @Context User user,
            @Context School school
    );

    // ─── Update (partial – ignore nulls) ──────────────

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "school", ignore = true)
    void updateEntityFromDto(UserProfileReqDto dto, @MappingTarget UserProfile entity);

    // ─── Response DTOs ────────────────────────────────

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "school.schoolId", target = "schoolId")
  //  @Mapping(source = "school.schoolName", target = "schoolName", qualifiedByName = "safeSchoolName")
    UserProfileRespDto toResponse(UserProfile entity);

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "user.username", target = "username")
    @Mapping(target = "role", expression = "java(entity.getUser() != null && entity.getUser().getRole() != null ? entity.getUser().getRole().name() : null)")
    @Mapping(source = "user.enabled", target = "enabled")
    @Mapping(source = "school.schoolId", target = "schoolId")
    @Mapping(source = "school.schoolName", target = "schoolName")
    @Mapping(target = "gender", expression = "java(entity.getGender() != null ? entity.getGender().name() : null)")
    UserProfileRespDetailsDto toResponseDtls(UserProfile entity);

    // ─── Null-safe mappings ───────────────────────────

    @Named("safeSchoolId")
    default Long safeSchoolId(School school) {
        return school != null ? school.getSchoolId() : null;
    }

    @Named("safeSchoolName")
    default String safeSchoolName(School school) {
        return school != null ? school.getSchoolName() : null;
    }

    // Optional reference mappings (usually not needed with @Context, but harmless)
    default User mapUser(Long userId) {
        if (userId == null) return null;
        User u = new User();
        u.setId(userId);
        return u;
    }

    default School mapSchool(Long schoolId) {
        if (schoolId == null) return null;
        School s = new School();
        s.setSchoolId(schoolId);
        return s;
    }
}