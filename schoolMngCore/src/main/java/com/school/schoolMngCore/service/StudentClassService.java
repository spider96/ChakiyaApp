package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.StudentClassReqDto;
import com.school.schoolMngCore.dto.StudentClassRespDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface StudentClassService {

    StudentClassRespDto assignStudentToClass(Long schoolId, StudentClassReqDto dto);

    StudentClassRespDto getCurrentEnrollment(Long studentId);

    Optional<StudentClassRespDto> findCurrentEnrollment(Long studentId);

    List<StudentClassRespDto> getActiveStudentsByClass(Long classId);

    Page<StudentClassRespDto> getEnrollmentsByClass(Long classId, Pageable pageable);

    StudentClassRespDto updateRollNumber(Long enrollmentId, String rollNumber);

    StudentClassRespDto promoteStudent(Long schoolId, Long oldEnrollmentId, StudentClassReqDto newDto);

    void deactivateEnrollment(Long enrollmentId);
}