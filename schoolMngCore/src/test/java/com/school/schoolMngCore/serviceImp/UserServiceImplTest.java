package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.UserReqDto;
import com.school.schoolMngCore.dto.UserRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.entity.UserProfile;
import com.school.schoolMngCore.enums.UserRole;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.mapper.UserMapper;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.repository.UserProfileRepository;
import com.school.schoolMngCore.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private SchoolRepository schoolRepository;
    @Mock
    private UserProfileRepository userProfileRepository;

    private final UserMapper userMapper = Mappers.getMapper(UserMapper.class);

    private UserServiceImpl userService;
    private School school;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(
                userRepository,
                passwordEncoder,
                userMapper,
                schoolRepository,
                userProfileRepository
        );
        school = School.builder()
                .schoolId(2L)
                .schoolName("UHS Chakiya")
                .code("UHS002")
                .build();
    }

    @Test
    void createTeacher_autoCreatesInitialUserProfile() {
        UserReqDto req = UserReqDto.builder()
                .username("shiv")
                .name("Shiv Kumar")
                .emailId("shiv@uhs.edu")
                .mobileNumber("9876543210")
                .password("secret123")
                .role(UserRole.ROLE_TEACHER)
                .build();

        when(userRepository.existsByUsername("shiv")).thenReturn(false);
        when(userRepository.existsByEmailId("shiv@uhs.edu")).thenReturn(false);
        when(userRepository.existsByMobileNumber("9876543210")).thenReturn(false);
        when(schoolRepository.findBySchoolId(2L)).thenReturn(Optional.of(school));
        when(passwordEncoder.encode("secret123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(21L);
            return u;
        });
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> {
            UserProfile p = inv.getArgument(0);
            p.setId(44L);
            return p;
        });

        UserRespDto resp = userService.createUser(req, 2L);

        assertEquals(21L, resp.getId());
        assertEquals(44L, resp.getProfileId());
        assertEquals(2L, resp.getSchoolId());
        assertEquals("Shiv Kumar", resp.getName());

        ArgumentCaptor<UserProfile> profileCaptor = ArgumentCaptor.forClass(UserProfile.class);
        verify(userProfileRepository).save(profileCaptor.capture());
        assertEquals("UHS Chakiya", profileCaptor.getValue().getSchoolName());
        assertEquals("shiv@uhs.edu", profileCaptor.getValue().getEmail());
    }

    @Test
    void createUser_throwsOnDuplicateUsername() {
        UserReqDto req = UserReqDto.builder()
                .username("dup")
                .name("Dup")
                .emailId("dup@uhs.edu")
                .mobileNumber("9876543210")
                .password("secret123")
                .role(UserRole.ROLE_TEACHER)
                .build();

        when(userRepository.existsByUsername("dup")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> userService.createUser(req, 2L));
        verifyNoInteractions(userProfileRepository);
    }

    @Test
    void updateUserStatus_togglesEnabledFlag() {
        User user = User.builder()
                .id(21L)
                .username("shiv")
                .name("Shiv Kumar")
                .role(UserRole.ROLE_TEACHER)
                .school(school)
                .enabled(true)
                .build();

        when(userRepository.findById(21L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(userProfileRepository.findByUserId(21L)).thenReturn(Optional.empty());

        UserRespDto resp = userService.updateUserStatus(21L, false);

        assertFalse(resp.isEnabled());
        assertFalse(user.isEnabled());
    }
}
