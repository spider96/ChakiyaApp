package com.school.schoolMngCore.serviceImp;


import com.school.schoolMngCore.dto.SchoolReqDto;
import com.school.schoolMngCore.dto.SchoolRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.mapper.SchoolMapper;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.service.SchoolService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SchoolServiceImpl implements SchoolService {

    private final SchoolRepository schoolRepository;
    private final SchoolMapper schoolMapper;

    @Override
    public SchoolRespDto createSchool(SchoolReqDto request) {
        if (schoolRepository.existsByCode(request.getCode())) {
            throw new IllegalArgumentException("School code already exists");
        }
        School school = schoolMapper.toEntity(request);
        return schoolMapper.toResponse(schoolRepository.save(school));
    }

    @Override
    @Transactional(readOnly = true)
    public SchoolRespDto getSchoolById(Long id) {
        return schoolRepository.findById(id)
                .map(schoolMapper::toResponse)
                .orElseThrow(() -> new RuntimeException("School not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public SchoolRespDto getSchoolByCode(String code) {
        return schoolRepository.findByCode(code)
                .map(schoolMapper::toResponse)
                .orElseThrow(() -> new RuntimeException("School not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SchoolRespDto> getAllSchools() {
        return schoolRepository.findAll()
                .stream()
                .map(schoolMapper::toResponse)
                .toList();
    }
}
