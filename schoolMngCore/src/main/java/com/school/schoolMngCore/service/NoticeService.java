package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.NoticeReqDto;
import com.school.schoolMngCore.dto.NoticeRespDto;

import java.util.List;

public interface NoticeService {

    NoticeRespDto publishNotice(Long schoolId, NoticeReqDto request);

    List<NoticeRespDto> getActiveNotices(Long schoolId);

    List<NoticeRespDto> getAllNotices(Long schoolId);

    NoticeRespDto getNoticeById(Long schoolId, Long noticeId);

    NoticeRespDto updateNotice(Long schoolId, Long noticeId, NoticeReqDto request);

    void deleteNotice(Long schoolId, Long noticeId);
}
