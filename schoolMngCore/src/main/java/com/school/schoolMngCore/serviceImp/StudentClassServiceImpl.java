package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.StudentClassReqDto;
import com.school.schoolMngCore.dto.StudentClassRespDto;
import com.school.schoolMngCore.entity.SchoolClass;
import com.school.schoolMngCore.entity.Student;
import com.school.schoolMngCore.entity.StudentClass;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.mapper.StudentClassMapper;
import com.school.schoolMngCore.repository.SchoolClassRepository;
import com.school.schoolMngCore.repository.StudentClassRepository;
import com.school.schoolMngCore.repository.StudentRepository;
import com.school.schoolMngCore.service.StudentClassService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class StudentClassServiceImpl implements StudentClassService {

    private static final Logger logger = LoggerFactory.getLogger(StudentClassServiceImpl.class);

    private final StudentClassRepository studentClassRepository;
    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StudentClassMapper studentClassMapper;

    @Override
    @Transactional
    public StudentClassRespDto assignStudentToClass(Long schoolId, StudentClassReqDto dto) {
        validateEnrollmentRequest(dto);

        logger.info("Assigning studentId: {} to classId: {} in schoolId: {}",
                dto.getStudentId(), dto.getSchoolClassId(), schoolId);

        Student student = getStudentOrThrow(dto.getStudentId());
        SchoolClass schoolClass = getSchoolClassOrThrow(dto.getSchoolClassId());

        validateSchoolOwnership(schoolClass, schoolId, "Target class");
        validateNoActiveEnrollmentInSameYear(student.getId(), schoolClass.getAcademicYear());
        validateRollNumberUniqueness(schoolClass.getId(), dto.getRollNumber());

        StudentClass enrollment = studentClassMapper.toEntity(dto);
        enrollment.setStudent(student);
        enrollment.setSchoolClass(schoolClass);
        enrollment.setActive(true);

        StudentClass saved = studentClassRepository.save(enrollment);

        logger.info("Enrollment created successfully → enrollmentId: {}, rollNumber: {}, studentId: {}, classId: {}",
                saved.getId(), saved.getRollNumber(), student.getId(), schoolClass.getId());

        return studentClassMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentClassRespDto getCurrentEnrollment(Long studentId) {
        return findCurrentEnrollment(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("No active class found for student ID: " + studentId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StudentClassRespDto> findCurrentEnrollment(Long studentId) {
        logger.info("Fetching current active enrollment for studentId: {}", studentId);

        return studentClassRepository.findAllByStudentIdAndActiveIsTrue(studentId)
                .stream()
                .findFirst()
                .map(studentClassMapper::toResponse);
    }



    @Override
    @Transactional(readOnly = true)
    public List<StudentClassRespDto> getActiveStudentsByClass(Long classId) {
        logger.info("Fetching currently active students in classId: {}", classId);

        return studentClassRepository.findBySchoolClassIdAndActiveIsTrue(classId)
                .stream()
                .map(studentClassMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StudentClassRespDto> getEnrollmentsByClass(Long classId, Pageable pageable) {
        logger.info("Fetching paginated enrollments for classId: {} (page: {}, size: {})",
                classId, pageable.getPageNumber(), pageable.getPageSize());

        return studentClassRepository.findBySchoolClassId(classId, pageable)
                .map(studentClassMapper::toResponse);
    }

    @Override
    @Transactional
    public StudentClassRespDto updateRollNumber(Long enrollmentId, String rollNumber) {
        if (!StringUtils.hasText(rollNumber)) {
            throw new BadRequestException("Roll number cannot be empty or null");
        }

        logger.info("Updating roll number for enrollmentId: {} to '{}'", enrollmentId, rollNumber);

        StudentClass enrollment = getEnrollmentOrThrow(enrollmentId);
        String trimmedRoll = rollNumber.trim();

        if (!trimmedRoll.equals(enrollment.getRollNumber()) &&
                studentClassRepository.existsBySchoolClassIdAndRollNumberAndActiveIsTrue(
                        enrollment.getSchoolClass().getId(), trimmedRoll)) {
            throw new BadRequestException("Roll number '" + trimmedRoll + "' is already in use in this class");
        }

        enrollment.setRollNumber(trimmedRoll);
        StudentClass updated = studentClassRepository.save(enrollment);

        logger.info("Roll number updated successfully → enrollmentId: {}, new roll: {}", updated.getId(), updated.getRollNumber());

        return studentClassMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public StudentClassRespDto promoteStudent(Long schoolId, Long oldEnrollmentId, StudentClassReqDto newDto) {
        logger.info("Promoting student from enrollmentId: {} to new classId: {}", oldEnrollmentId, newDto.getSchoolClassId());

        StudentClass oldEnrollment = getEnrollmentOrThrow(oldEnrollmentId);
        SchoolClass newSchoolClass = getSchoolClassOrThrow(newDto.getSchoolClassId());

        validateSchoolOwnership(oldEnrollment.getSchoolClass(), schoolId, "Old class");
        validateSchoolOwnership(newSchoolClass, schoolId, "New class");

        // Deactivate old enrollment
        oldEnrollment.setActive(false);
        studentClassRepository.saveAndFlush(oldEnrollment);
        logger.info("Old enrollment deactivated -> id: {}", oldEnrollment.getId());

        // Assign to new class (reuses validation logic)
        return assignStudentToClass(schoolId, newDto);
    }

    @Override
    @Transactional
    public void deactivateEnrollment(Long enrollmentId) {
        logger.info("Deactivating enrollmentId: {}", enrollmentId);

        StudentClass enrollment = getEnrollmentOrThrow(enrollmentId);

        if (!enrollment.isActive()) {
            logger.warn("Enrollment already inactive → id: {}", enrollmentId);
            return;
        }

        enrollment.setActive(false);
        studentClassRepository.save(enrollment);

        logger.info("Enrollment deactivated successfully → id: {}", enrollmentId);
    }

    // ────────────────────────────────────────────────
    //  Private Helper Methods
    // ────────────────────────────────────────────────

    private void validateEnrollmentRequest(StudentClassReqDto dto) {
        if (dto.getStudentId() == null || dto.getSchoolClassId() == null) {
            throw new BadRequestException("Student ID and Class ID are required for enrollment");
        }
    }

    private Student getStudentOrThrow(Long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + studentId));
    }

    private SchoolClass getSchoolClassOrThrow(Long classId) {
        return schoolClassRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("School class not found with ID: " + classId));
    }

    private StudentClass getEnrollmentOrThrow(Long enrollmentId) {
        return studentClassRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with ID: " + enrollmentId));
    }

    private void validateSchoolOwnership(SchoolClass schoolClass, Long expectedSchoolId, String context) {
        if (!schoolClass.getSchool().getSchoolId().equals(expectedSchoolId)) {
            throw new BadRequestException(context + " does not belong to school ID: " + expectedSchoolId);
        }
    }

    private void validateNoActiveEnrollmentInSameYear(Long studentId, String academicYear) {
        if (studentClassRepository.existsByStudentIdAndSchoolClassAcademicYearAndActiveIsTrue(studentId, academicYear)) {
            throw new BadRequestException(
                    "Student is already enrolled in an active class for academic year: " + academicYear);
        }
    }

    private void validateRollNumberUniqueness(Long classId, String rollNumber) {
        if (StringUtils.hasText(rollNumber) &&
                studentClassRepository.existsBySchoolClassIdAndRollNumberAndActiveIsTrue(classId, rollNumber)) {
            throw new BadRequestException("Roll number '" + rollNumber + "' is already assigned in this class");
        }
    }
}