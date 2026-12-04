package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.SubjectReqDto;
import com.school.schoolMngCore.dto.SubjectRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.Subject;
import com.school.schoolMngCore.exception.ConflictException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.repository.ExamSubjectRepository;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.repository.SubjectRepository;
import com.school.schoolMngCore.service.SubjectService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectServiceImpl implements SubjectService {

    private static final Logger logger = LoggerFactory.getLogger(SubjectServiceImpl.class);

    private final SubjectRepository subjectRepository;
    private final SchoolRepository schoolRepository;
    private final ExamSubjectRepository examSubjectRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SubjectRespDto> getSubjects(Long schoolId, boolean activeOnly) {
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }
        List<Subject> subjects = activeOnly
                ? subjectRepository.findBySchoolSchoolIdAndActiveTrueOrderByNameAsc(schoolId)
                : subjectRepository.findBySchoolSchoolIdOrderByNameAsc(schoolId);
        return subjects.stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public SubjectRespDto createSubject(Long schoolId, SubjectReqDto request) {
        School school = schoolRepository.findBySchoolId(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School not found with ID: " + schoolId));

        String cleanName = request.getName().trim();
        if (subjectRepository.existsBySchoolSchoolIdAndNameIgnoreCase(schoolId, cleanName)) {
            throw new ConflictException("Subject '" + cleanName + "' already exists in this school");
        }

        Subject subject = Subject.builder()
                .school(school)
                .name(cleanName)
                .code(StringUtils.hasText(request.getCode()) ? request.getCode().trim().toUpperCase() : null)
                .description(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null)
                .active(request.getActive() == null || request.getActive())
                .build();

        Subject saved = subjectRepository.save(subject);
        logger.info("Created subject id={} name={} for schoolId={}", saved.getId(), saved.getName(), schoolId);
        return toDto(saved);
    }

    @Override
    @Transactional
    public SubjectRespDto updateSubject(Long schoolId, Long subjectId, SubjectReqDto request) {
        Subject subject = subjectRepository.findByIdAndSchoolSchoolId(subjectId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with ID: " + subjectId));

        String cleanName = request.getName().trim();
        if (subjectRepository.existsBySchoolSchoolIdAndNameIgnoreCaseAndIdNot(schoolId, cleanName, subjectId)) {
            throw new ConflictException("Subject '" + cleanName + "' already exists in this school");
        }

        subject.setName(cleanName);
        subject.setCode(StringUtils.hasText(request.getCode()) ? request.getCode().trim().toUpperCase() : null);
        subject.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null);
        if (request.getActive() != null) {
            subject.setActive(request.getActive());
        }

        Subject saved = subjectRepository.save(subject);
        return toDto(saved);
    }

    @Override
    @Transactional
    public SubjectRespDto toggleSubjectActive(Long schoolId, Long subjectId) {
        Subject subject = subjectRepository.findByIdAndSchoolSchoolId(subjectId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with ID: " + subjectId));
        subject.setActive(!subject.isActive());
        return toDto(subjectRepository.save(subject));
    }

    @Override
    @Transactional
    public void deleteSubject(Long schoolId, Long subjectId) {
        Subject subject = subjectRepository.findByIdAndSchoolSchoolId(subjectId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with ID: " + subjectId));

        if (examSubjectRepository.existsBySubjectId(subjectId)) {
            throw new ConflictException("Subject is assigned to existing exams. Deactivate it instead of deleting.");
        }

        subjectRepository.delete(subject);
    }

    private SubjectRespDto toDto(Subject subject) {
        return SubjectRespDto.builder()
                .id(subject.getId())
                .schoolId(subject.getSchool().getSchoolId())
                .name(subject.getName())
                .code(subject.getCode())
                .description(subject.getDescription())
                .active(subject.isActive())
                .createdAt(subject.getCreatedAt())
                .build();
    }
}
