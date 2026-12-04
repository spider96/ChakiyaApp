package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.StudentClassReqDto;
import com.school.schoolMngCore.dto.StudentClassRespDto;
import com.school.schoolMngCore.dto.StudentReqDto;
import com.school.schoolMngCore.dto.StudentRespDto;
import com.school.schoolMngCore.entity.School;
import com.school.schoolMngCore.entity.Student;
import com.school.schoolMngCore.entity.StudentClass;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ConflictException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.mapper.StudentMapper;
import com.school.schoolMngCore.repository.AttendanceRepository;
import com.school.schoolMngCore.repository.SchoolRepository;
import com.school.schoolMngCore.repository.StudentClassRepository;
import com.school.schoolMngCore.repository.StudentRepository;
import com.school.schoolMngCore.service.StudentClassService;
import com.school.schoolMngCore.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentServiceImpl implements StudentService {

    private static final Logger logger = LoggerFactory.getLogger(StudentServiceImpl.class);

    private final StudentRepository studentRepository;
    private final SchoolRepository schoolRepository;
    private final StudentClassRepository studentClassRepository;
    private final AttendanceRepository attendanceRepository;
    private final StudentMapper studentMapper;
    private final StudentClassService studentClassService;

    @Override
    @Transactional
    public StudentRespDto createStudent(Long schoolId, StudentReqDto dto) {
        if (dto.getSchoolId() != null && !dto.getSchoolId().equals(schoolId)) {
            throw new BadRequestException("School ID mismatch between path and payload");
        }
        dto.setSchoolId(schoolId);

        logger.info("Creating student: name={}, schoolId={}, admission={}",
                dto.getName(), schoolId, dto.getAdmissionNumber());

        validateStudentCreation(dto);

        School school = getSchoolOrThrow(schoolId);

        checkAadhaarUniqueness(dto.getAadharNumber(), dto.isAadhar());
        checkAdmissionNumberUniqueness(dto.getAdmissionNumber(), school.getSchoolId());

        Student student = studentMapper.toEntity(dto, school);
        student.setActive(true);
        Student savedStudent = studentRepository.save(student);

        logger.info("Student created -> id: {}, name: {}", savedStudent.getId(), savedStudent.getName());

        StudentClassRespDto classInfo = null;
        if (dto.getSchoolClassId() != null) {
            StudentClassReqDto classReq = StudentClassReqDto.builder()
                    .studentId(savedStudent.getId())
                    .schoolClassId(dto.getSchoolClassId())
                    .rollNumber(dto.getRollNumber())
                    .build();

            classInfo = studentClassService.assignStudentToClass(school.getSchoolId(), classReq);
            logger.info("Initial class assignment -> classId: {}, roll: {}",
                    dto.getSchoolClassId(), dto.getRollNumber());
        }

        StudentRespDto response = studentMapper.toResponse(savedStudent);
        enrichWithCurrentClassInfo(response, classInfo);

        return response;
    }

    @Override
    @Transactional
    public StudentRespDto updateStudent(Long schoolId, Long studentId, StudentReqDto dto) {
        logger.info("Updating student id: {} in schoolId: {}", studentId, schoolId);

        Student existing = getStudentInSchoolOrThrow(schoolId, studentId);
        validateUpdateRequest(dto, existing);
        updateStudentFields(existing, dto);

        Student updated = studentRepository.save(existing);
        logger.info("Student updated -> id: {}, name: {}", updated.getId(), updated.getName());

        StudentRespDto response = studentMapper.toResponse(updated);
        enrichWithCurrentClassInfo(response, null);

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public StudentRespDto getStudentById(Long schoolId, Long studentId) {
        logger.info("Fetching student id: {} in schoolId: {}", studentId, schoolId);

        Student student = getStudentInSchoolOrThrow(schoolId, studentId);
        StudentRespDto dto = studentMapper.toResponse(student);
        enrichWithCurrentClassInfo(dto, null);

        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentRespDto> getAllStudentsBySchool(Long schoolId, String status) {
        logger.info("Fetching students for schoolId: {} with status: {}", schoolId, status);

        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }

        String normalized = status == null ? "ACTIVE" : status.trim().toUpperCase();
        List<Student> students;
        if ("ALL".equals(normalized)) {
            students = studentRepository.findBySchoolSchoolId(schoolId);
        } else if ("INACTIVE".equals(normalized) || "ARCHIVED".equals(normalized)) {
            students = studentRepository.findBySchoolSchoolIdAndActive(schoolId, false);
        } else {
            students = studentRepository.findBySchoolSchoolIdAndActiveIsTrue(schoolId);
        }

        return students.stream()
                .map(student -> {
                    StudentRespDto dto = studentMapper.toResponse(student);
                    enrichWithCurrentClassInfo(dto, null);
                    return dto;
                })
                .toList();
    }

    @Override
    @Transactional
    public void softDeleteStudent(Long schoolId, Long studentId, String deletedBy) {
        logger.info("Soft deleting (archiving) student id: {} in schoolId: {} by {}", studentId, schoolId, deletedBy);

        Student student = getStudentInSchoolOrThrow(schoolId, studentId);
        student.setActive(false);
        student.setDeletedAt(LocalDateTime.now());
        student.setDeletedBy(deletedBy);
        studentRepository.save(student);

        // Deactivate active class enrollments so archived student drops out of active rosters
        List<StudentClass> activeEnrollments = studentClassRepository.findAllByStudentIdAndActiveIsTrue(studentId);
        for (StudentClass enrollment : activeEnrollments) {
            enrollment.setActive(false);
            studentClassRepository.save(enrollment);
        }

        logger.info("Student soft-deleted successfully -> id: {}", studentId);
    }

    @Override
    @Transactional
    public StudentRespDto restoreStudent(Long schoolId, Long studentId) {
        logger.info("Restoring soft-deleted student id: {} in schoolId: {}", studentId, schoolId);

        Student student = getStudentInSchoolOrThrow(schoolId, studentId);
        student.setActive(true);
        student.setDeletedAt(null);
        student.setDeletedBy(null);
        Student saved = studentRepository.save(student);

        StudentRespDto dto = studentMapper.toResponse(saved);
        enrichWithCurrentClassInfo(dto, null);
        return dto;
    }

    @Override
    @Transactional
    public void hardDeleteStudent(Long schoolId, Long studentId) {
        logger.warn("Permanently deleting student id: {} in schoolId: {}", studentId, schoolId);

        Student student = getStudentInSchoolOrThrow(schoolId, studentId);

        // Step 1: Delete attendance rows referencing student's enrollments
        attendanceRepository.deleteByStudentClassStudentId(studentId);

        // Step 2: Delete class enrollments
        studentClassRepository.deleteByStudentId(studentId);

        // Step 3: Delete student record
        studentRepository.delete(student);

        logger.info("Student permanently deleted -> id: {}", studentId);
    }

    // ────────────────────────────────────────────────
    //  Validation & Helper Methods
    // ────────────────────────────────────────────────

    private void validateStudentCreation(StudentReqDto dto) {
        if (dto.getSchoolId() == null) {
            throw new BadRequestException("School ID is required");
        }
        if (!StringUtils.hasText(dto.getName())) {
            throw new BadRequestException("Student name is required");
        }
    }

    private void validateUpdateRequest(StudentReqDto dto, Student existing) {
        if (dto.getSchoolId() != null && !dto.getSchoolId().equals(existing.getSchool().getSchoolId())) {
            throw new BadRequestException("Cannot change school after creation");
        }
    }

    private School getSchoolOrThrow(Long schoolId) {
        return schoolRepository.findBySchoolId(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School not found with ID: " + schoolId));
    }

    private Student getStudentInSchoolOrThrow(Long schoolId, Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + studentId));
        if (!student.getSchool().getSchoolId().equals(schoolId)) {
            throw new BadRequestException("Student does not belong to school ID: " + schoolId);
        }
        return student;
    }

    private void checkAadhaarUniqueness(String aadhaar, boolean isAadharProvided) {
        if (isAadharProvided && StringUtils.hasText(aadhaar)) {
            if (studentRepository.existsByAadharNumber(aadhaar)) {
                throw new ConflictException("Aadhaar number already registered");
            }
        }
    }

    private void checkAdmissionNumberUniqueness(String admissionNo, Long schoolId) {
        if (StringUtils.hasText(admissionNo)) {
            if (studentRepository.existsByAdmissionNumberAndSchoolSchoolId(admissionNo, schoolId)) {
                throw new ConflictException("Admission number already exists in this school");
            }
        }
    }

    private void updateStudentFields(Student student, StudentReqDto dto) {
        if (StringUtils.hasText(dto.getName())) {
            student.setName(dto.getName());
        }
        if (StringUtils.hasText(dto.getFatherName())) {
            student.setFatherName(dto.getFatherName());
        }
        if (StringUtils.hasText(dto.getMotherName())) {
            student.setMotherName(dto.getMotherName());
        }
        if (dto.getGender() != null) {
            student.setGender(dto.getGender());
        }
        if (dto.getDateOfBirth() != null) {
            student.setDateOfBirth(dto.getDateOfBirth());
        }
        if (StringUtils.hasText(dto.getStudentAddress())) {
            student.setStudentAddress(dto.getStudentAddress());
        }
        if (StringUtils.hasText(dto.getDistrict())) {
            student.setDistrict(dto.getDistrict());
        }
        if (StringUtils.hasText(dto.getBlock())) {
            student.setBlock(dto.getBlock());
        }
        if (StringUtils.hasText(dto.getMobileNumber())) {
            student.setMobileNumber(dto.getMobileNumber());
        }
        if (StringUtils.hasText(dto.getEmail())) {
            student.setEmail(dto.getEmail());
        }
        if (StringUtils.hasText(dto.getImage())) {
            student.setImage(dto.getImage());
        }
        if (StringUtils.hasText(dto.getSocialCategory())) {
            student.setSocialCategory(dto.getSocialCategory());
        }
        if (StringUtils.hasText(dto.getReligion())) {
            student.setReligion(dto.getReligion());
        }
        student.setAadhar(dto.isAadhar());
        if (dto.isAadhar() && StringUtils.hasText(dto.getAadharNumber())) {
            if (!dto.getAadharNumber().equals(student.getAadharNumber()) &&
                    studentRepository.existsByAadharNumber(dto.getAadharNumber())) {
                throw new ConflictException("Aadhaar number already in use");
            }
            student.setAadharNumber(dto.getAadharNumber());
        }
        if (StringUtils.hasText(dto.getAdmissionNumber())) {
            if (!dto.getAdmissionNumber().equals(student.getAdmissionNumber()) &&
                    studentRepository.existsByAdmissionNumberAndSchoolSchoolId(
                            dto.getAdmissionNumber(), student.getSchool().getSchoolId())) {
                throw new ConflictException("Admission number already exists in this school");
            }
            student.setAdmissionNumber(dto.getAdmissionNumber());
        }
        if (dto.getDateOfAdmission() != null) {
            student.setDateOfAdmission(dto.getDateOfAdmission());
        }
        if (StringUtils.hasText(dto.getAccountNo())) {
            student.setAccountNo(dto.getAccountNo());
        }
        if (StringUtils.hasText(dto.getAccountHolderName())) {
            student.setAccountHolderName(dto.getAccountHolderName());
        }
        if (StringUtils.hasText(dto.getStudentBankName())) {
            student.setStudentBankName(dto.getStudentBankName());
        }
        if (StringUtils.hasText(dto.getIfsc())) {
            student.setIfsc(dto.getIfsc());
        }
        if (dto.getActive() != null) {
            student.setActive(dto.getActive());
        }
    }

    private void enrichWithCurrentClassInfo(StudentRespDto dto, StudentClassRespDto providedClassInfo) {
        StudentClassRespDto classInfo = providedClassInfo;

        if (classInfo == null) {
            try {
                classInfo = studentClassService.getCurrentEnrollment(dto.getId());
            } catch (ResourceNotFoundException e) {
                classInfo = null;
            }
        }

        if (classInfo != null) {
            dto.setStudentClassId(classInfo.getId());
            dto.setSchoolClassId(classInfo.getSchoolClassId());
            dto.setAcademicYear(classInfo.getAcademicYear());
            dto.setClassName(classInfo.getClassName());
            dto.setSection(classInfo.getSection());
            dto.setRollNumber(classInfo.getRollNumber());
        }
    }
}
