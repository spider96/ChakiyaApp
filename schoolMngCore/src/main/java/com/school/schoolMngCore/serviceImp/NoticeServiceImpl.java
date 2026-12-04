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
import com.school.schoolMngCore.service.NoticeService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class NoticeServiceImpl implements NoticeService {

    private static final Logger logger = LoggerFactory.getLogger(NoticeServiceImpl.class);

    private final NoticeRepository noticeRepository;
    private final SchoolRepository schoolRepository;
    private final NoticeMapper noticeMapper;

    @Override
    public NoticeRespDto publishNotice(Long schoolId, NoticeReqDto request) {
        logger.info("Publishing notice for schoolId: {}, title: {}", schoolId, request.getTitle());

        validateSchoolIdMatch(schoolId, request.getSchoolId());
        School school = getSchoolOrThrow(schoolId);

        Notice notice = noticeMapper.toEntity(request);
        notice.setSchool(school);
        if (!StringUtils.hasText(notice.getShortDescription())) {
            notice.setShortDescription(deriveShortDescription(notice.getDescription()));
        }

        Notice saved = noticeRepository.save(notice);
        logger.info("Notice published with ID: {}", saved.getId());
        return noticeMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoticeRespDto> getActiveNotices(Long schoolId) {
        logger.info("Fetching active notices for schoolId: {}", schoolId);
        ensureSchoolExists(schoolId);

        return noticeRepository.findActiveNoticesBySchoolId(schoolId, LocalDate.now())
                .stream()
                .map(noticeMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoticeRespDto> getAllNotices(Long schoolId) {
        logger.info("Fetching all notices for schoolId: {}", schoolId);
        ensureSchoolExists(schoolId);

        return noticeRepository.findBySchool_SchoolIdOrderByCreatedAtDescIdDesc(schoolId)
                .stream()
                .map(noticeMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public NoticeRespDto getNoticeById(Long schoolId, Long noticeId) {
        logger.info("Fetching noticeId: {} for schoolId: {}", noticeId, schoolId);
        Notice notice = getNoticeOrThrow(schoolId, noticeId);
        return noticeMapper.toResponse(notice);
    }

    @Override
    public NoticeRespDto updateNotice(Long schoolId, Long noticeId, NoticeReqDto request) {
        logger.info("Updating noticeId: {} for schoolId: {}", noticeId, schoolId);

        validateSchoolIdMatch(schoolId, request.getSchoolId());
        Notice existing = getNoticeOrThrow(schoolId, noticeId);

        noticeMapper.updateEntityFromDto(request, existing);
        if (!StringUtils.hasText(existing.getShortDescription())) {
            existing.setShortDescription(deriveShortDescription(existing.getDescription()));
        }

        Notice updated = noticeRepository.save(existing);
        return noticeMapper.toResponse(updated);
    }

    @Override
    public void deleteNotice(Long schoolId, Long noticeId) {
        logger.info("Deleting noticeId: {} for schoolId: {}", noticeId, schoolId);
        Notice existing = getNoticeOrThrow(schoolId, noticeId);
        noticeRepository.delete(existing);
    }

    private void validateSchoolIdMatch(Long pathSchoolId, Long bodySchoolId) {
        if (bodySchoolId != null && !bodySchoolId.equals(pathSchoolId)) {
            throw new BadRequestException("School ID mismatch between path and payload");
        }
    }

    private School getSchoolOrThrow(Long schoolId) {
        return schoolRepository.findBySchoolId(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School not found with ID: " + schoolId));
    }

    private void ensureSchoolExists(Long schoolId) {
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }
    }

    private Notice getNoticeOrThrow(Long schoolId, Long noticeId) {
        return noticeRepository.findByIdAndSchool_SchoolId(noticeId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Notice not found with ID: " + noticeId));
    }

    private String deriveShortDescription(String description) {
        if (!StringUtils.hasText(description)) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.length() <= 160 ? trimmed : trimmed.substring(0, 157) + "...";
    }
}
