package com.school.schoolMngCore.service;

import com.school.schoolMngCore.dto.StudentReqDto;
import com.school.schoolMngCore.dto.StudentRespDto;

import java.util.List;

public interface StudentService {
    StudentRespDto createStudent(Long schoolId, StudentReqDto dto);
    StudentRespDto updateStudent(Long schoolId, Long studentId, StudentReqDto dto);
    StudentRespDto getStudentById(Long schoolId, Long studentId);
    List<StudentRespDto> getAllStudentsBySchool(Long schoolId, String status);
    void softDeleteStudent(Long schoolId, Long studentId, String deletedBy);
    StudentRespDto restoreStudent(Long schoolId, Long studentId);
    void hardDeleteStudent(Long schoolId, Long studentId);
}
