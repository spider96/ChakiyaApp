package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.NoticeReqDto;
import com.school.schoolMngCore.dto.NoticeRespDto;
import com.school.schoolMngCore.entity.Notice;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.mapper.NoticeMapper;
import com.school.schoolMngCore.repository.NoticeRepository;
import com.school.schoolMngCore.repository.SchoolRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NoticeServiceImplTest {

    @Mock
    private NoticeRepository noticeRepository;

    @Mock
    private SchoolRepository schoolRepository;

    private final NoticeMapper noticeMapper = Mappers.getMapper(NoticeMapper.class);

    private NoticeServiceImpl noticeService;

    private School school;

    @BeforeEach
    void setUp() {
        noticeService = new NoticeServiceImpl(noticeRepository, schoolRepository, noticeMapper);
        school = School.builder()
                .schoolId(2L)
                .schoolName("UHS Chakiya")
                .code("UHS002")
                .build();
    }

    @Test
    void publishNotice_setsSchoolAndDerivesShortDescription() {
        NoticeReqDto req = NoticeReqDto.builder()
                .schoolId(2L)
                .title("PTM Notice")
                .description("Parent teacher meeting will be held next Monday at 10 AM.")
                .validTill(LocalDate.now().plusDays(7))
                .build();

        when(schoolRepository.findBySchoolId(2L)).thenReturn(Optional.of(school));
        when(noticeRepository.save(any(Notice.class))).thenAnswer(inv -> {
            Notice n = inv.getArgument(0);
            n.setId(15L);
            n.setCreatedAt(LocalDateTime.now());
            return n;
        });

        NoticeRespDto resp = noticeService.publishNotice(2L, req);

        assertNotNull(resp);
        assertEquals(15L, resp.getId());
        assertEquals(2L, resp.getSchoolId());
        assertEquals("PTM Notice", resp.getTitle());
        assertEquals("Parent teacher meeting will be held next Monday at 10 AM.", resp.getShortDescription());
        assertNotNull(resp.getCreatedAt());
    }

    @Test
    void publishNotice_throwsWhenSchoolIdMismatchesPath() {
        NoticeReqDto req = NoticeReqDto.builder()
                .schoolId(99L)
                .title("Test")
                .description("Details")
                .build();

        assertThrows(BadRequestException.class, () -> noticeService.publishNotice(2L, req));
        verifyNoInteractions(noticeRepository);
    }

    @Test
    void getActiveNotices_returnsMappedNotices() {
        Notice notice = new Notice();
        notice.setId(5L);
        notice.setSchool(school);
        notice.setTitle("Holiday");
        notice.setShortDescription("School closed tomorrow");
        notice.setDescription("School closed tomorrow for festival.");

        when(schoolRepository.existsBySchoolId(2L)).thenReturn(true);
        when(noticeRepository.findActiveNoticesBySchoolId(eq(2L), any(LocalDate.class)))
                .thenReturn(List.of(notice));

        List<NoticeRespDto> result = noticeService.getActiveNotices(2L);

        assertEquals(1, result.size());
        assertEquals(5L, result.get(0).getId());
        assertEquals(2L, result.get(0).getSchoolId());
        assertEquals("Holiday", result.get(0).getTitle());
    }

    @Test
    void updateNotice_updatesFieldsAndPreservesSchool() {
        Notice existing = new Notice();
        existing.setId(10L);
        existing.setSchool(school);
        existing.setTitle("Old Title");
        existing.setDescription("Old Description");

        NoticeReqDto req = NoticeReqDto.builder()
                .title("New Title")
                .shortDescription("New Short")
                .description("New Description")
                .validTill(LocalDate.now().plusDays(3))
                .build();

        when(noticeRepository.findByIdAndSchool_SchoolId(10L, 2L)).thenReturn(Optional.of(existing));
        when(noticeRepository.save(existing)).thenReturn(existing);

        NoticeRespDto resp = noticeService.updateNotice(2L, 10L, req);

        assertEquals(10L, resp.getId());
        assertEquals(2L, resp.getSchoolId());
        assertEquals("New Title", resp.getTitle());
        assertEquals("New Short", resp.getShortDescription());
        assertEquals("New Description", resp.getDescription());
    }

    @Test
    void deleteNotice_throwsWhenNotFoundInSchool() {
        when(noticeRepository.findByIdAndSchool_SchoolId(404L, 2L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> noticeService.deleteNotice(2L, 404L));
        verify(noticeRepository, never()).delete(any());
    }
}
