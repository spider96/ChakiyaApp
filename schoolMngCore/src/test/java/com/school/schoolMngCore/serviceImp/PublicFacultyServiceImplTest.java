package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.PublicFacultyDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.entity.UserProfile;
import com.school.schoolMngCore.enums.UserRole;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.repository.UserProfileRepository;
import com.school.schoolMngCore.repository.UserRepository;
import com.school.schoolMngCore.service.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicFacultyServiceImplTest {

    @Mock
    private SchoolRepository schoolRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private StorageService storageService;

    private PublicFacultyServiceImpl publicFacultyService;

    @BeforeEach
    void setUp() {
        publicFacultyService = new PublicFacultyServiceImpl(
                schoolRepository,
                userRepository,
                userProfileRepository,
                storageService
        );
    }

    @Test
    void getPublicFacultyBySchool_returnsProfileAndPreSignedAvatarWithoutPii() {
        School school = new School();
        school.setSchoolId(2L);
        school.setSchoolName("UHS Chakiya");

        User u1 = User.builder()
                .id(10L)
                .name("Zoya")
                .username("zoya")
                .role(UserRole.ROLE_TEACHER)
                .enabled(true)
                .school(school)
                .build();
        User u2 = User.builder()
                .id(11L)
                .name("Aman Kumar")
                .username("aman")
                .role(UserRole.ROLE_TEACHER)
                .enabled(true)
                .school(school)
                .build();

        UserProfile p1 = new UserProfile();
        p1.setId(100L);
        p1.setUser(u1);
        p1.setSchool(school);
        p1.setName("Zoya Verma");
        p1.setAppointedSubject("Mathematics");
        p1.setClassCategory("GT (11-12)");
        p1.setNatureOfAppointment("School Teacher (BPSC)");
        p1.setDateOfJoiningService(LocalDate.now().minusYears(5));
        p1.setImageUrl("avatar10.jpg");

        when(schoolRepository.existsBySchoolId(2L)).thenReturn(true);
        when(userRepository.findBySchool_SchoolIdAndRoleAndEnabledTrueOrderByNameAsc(2L, UserRole.ROLE_TEACHER))
                .thenReturn(List.of(u2, u1));
        when(userProfileRepository.findBySchool_SchoolIdAndUser_RoleAndUser_EnabledTrue(2L, UserRole.ROLE_TEACHER))
                .thenReturn(List.of(p1));
        when(storageService.generateSignedParams("avatar10.jpg"))
                .thenReturn(Map.of("file", "avatar10.jpg", "exp", "9999999999", "sig", "abcSig"));

        List<PublicFacultyDto> result = publicFacultyService.getPublicFacultyBySchool(2L, "http://192.168.31.227:8080");

        assertEquals(2, result.size());
        // Sorted alphabetically by effective name: Aman Kumar before Zoya Verma
        assertEquals("Aman Kumar", result.get(0).getName());
        assertNull(result.get(0).getPhotoUrl());

        PublicFacultyDto zoya = result.get(1);
        assertEquals("Zoya Verma", zoya.getName());
        assertEquals("Mathematics", zoya.getAppointedSubject());
        assertEquals("GT (11-12)", zoya.getClassCategory());
        assertEquals(5, zoya.getExperienceYears());
        assertEquals(
                "http://192.168.31.227:8080/api/upload/view?file=avatar10.jpg&exp=9999999999&sig=abcSig",
                zoya.getPhotoUrl()
        );
    }

    @Test
    void getPublicFacultyBySchool_throwsWhenSchoolMissing() {
        when(schoolRepository.existsBySchoolId(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> publicFacultyService.getPublicFacultyBySchool(99L, "http://localhost:8080"));
        verifyNoInteractions(userRepository, userProfileRepository, storageService);
    }
}
