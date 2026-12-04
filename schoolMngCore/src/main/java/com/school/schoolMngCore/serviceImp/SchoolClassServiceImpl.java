package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.SchoolClassReqDto;
import com.school.schoolMngCore.dto.SchoolClassRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.SchoolClass;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.mapper.SchoolClassMapper;
import com.school.schoolMngCore.repository.SchoolClassRepository;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.repository.StudentClassRepository;
import com.school.schoolMngCore.service.SchoolClassService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SchoolClassServiceImpl implements SchoolClassService {

    private static final Logger logger = LoggerFactory.getLogger(SchoolClassServiceImpl.class);

    private final SchoolClassRepository schoolClassRepository;
    private final SchoolRepository schoolRepository;
    private final StudentClassRepository studentClassRepository;
    private final SchoolClassMapper schoolClassMapper;

    @Override
    @Transactional
    public SchoolClassRespDto createClass(Long schoolId, SchoolClassReqDto dto) {
        logger.info("Creating class for schoolId: {} - {}-{} ({})", schoolId, dto.getClassName(), dto.getSection(), dto.getAcademicYear());

        if (dto.getSchoolId() == null || !dto.getSchoolId().equals(schoolId)) {
            throw new BadRequestException("School ID mismatch");
        }

        School school = schoolRepository.findBySchoolId(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School not found with ID: " + schoolId));

        if (schoolClassRepository.existsBySchool_SchoolIdAndClassNameAndSectionAndAcademicYear(
                schoolId, dto.getClassName(), dto.getSection(), dto.getAcademicYear())) {
            throw new BadRequestException("Class already exists for this academic year");
        }

        SchoolClass schoolClass = schoolClassMapper.toEntity(dto);
        schoolClass.setSchool(school);
        schoolClass.setActive(true);

        SchoolClass saved = schoolClassRepository.save(schoolClass);
        logger.info("Class created with ID: {}", saved.getId());
        return schoolClassMapper.toDto(saved);
    }

    @Override
    @Transactional
    public SchoolClassRespDto updateClass(Long classId, SchoolClassReqDto dto) {
        logger.info("Updating class ID: {}", classId);

        SchoolClass existing = schoolClassRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found with ID: " + classId));

        // Prevent changing unique keys if they would violate constraint
        if (!existing.getClassName().equals(dto.getClassName()) ||
                !existing.getSection().equals(dto.getSection()) ||
                !existing.getAcademicYear().equals(dto.getAcademicYear())) {
            if (schoolClassRepository.existsBySchool_SchoolIdAndClassNameAndSectionAndAcademicYear(
                    existing.getSchool().getSchoolId(), dto.getClassName(), dto.getSection(), dto.getAcademicYear())) {
                throw new BadRequestException("Updated class details already exist");
            }
        }

        schoolClassMapper.updateFromDto(dto, existing);
        SchoolClass updated = schoolClassRepository.save(existing);
        logger.info("Class updated with ID: {}", updated.getId());
        return schoolClassMapper.toDto(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public SchoolClassRespDto getById(Long classId) {
        logger.info("Fetching class by ID: {}", classId);
        return schoolClassRepository.findById(classId)
                .map(schoolClassMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found with ID: " + classId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SchoolClassRespDto> getAllClassesBySchool(Long schoolId, Pageable pageable) {
        logger.info("Fetching all classes for schoolId: {} (paginated)", schoolId);
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }
        return schoolClassRepository.findBySchool_SchoolId(schoolId, pageable)
                .map(schoolClassMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SchoolClassRespDto> getActiveClasses(Long schoolId) {
        logger.info("Fetching active classes for schoolId: {}", schoolId);
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }
        return schoolClassRepository.findBySchool_SchoolIdAndActiveTrue(schoolId).stream()
                .map(schoolClassMapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public void deactivateClass(Long classId) {
        logger.info("Deactivating class ID: {}", classId);
        SchoolClass schoolClass = schoolClassRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found with ID: " + classId));
        schoolClass.setActive(false);
        schoolClassRepository.save(schoolClass);
    }

    @Override
    @Transactional
    public void activateClass(Long classId) {
        logger.info("Activating class ID: {}", classId);
        SchoolClass schoolClass = schoolClassRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found with ID: " + classId));
        schoolClass.setActive(true);
        schoolClassRepository.save(schoolClass);
    }

    @Override
    @Transactional
    public void deleteClass(Long classId) {
        logger.warn("Deleting class ID: {}", classId);
        if (!schoolClassRepository.existsById(classId)) {
            throw new ResourceNotFoundException("Class not found with ID: " + classId);
        }
        if (studentClassRepository.existsBySchoolClassId(classId)) {
            throw new BadRequestException("Cannot delete class with student enrollments. Deactivate the class instead.");
        }
        schoolClassRepository.deleteById(classId);
    }
}