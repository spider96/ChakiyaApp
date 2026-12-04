package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.*;
import com.school.schoolMngCore.entity.*;
import com.school.schoolMngCore.enums.*;
import com.school.schoolMngCore.exception.BadRequestException;
import com.school.schoolMngCore.exception.ConflictException;
import com.school.schoolMngCore.exception.ResourceNotFoundException;
import com.school.schoolMngCore.repository.*;
import com.school.schoolMngCore.service.ExamService;
import com.school.schoolMngCore.util.ExamResultCalculator;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamServiceImpl implements ExamService {

    private static final Logger logger = LoggerFactory.getLogger(ExamServiceImpl.class);

    private final ExamRepository examRepository;
    private final ExamClassRepository examClassRepository;
    private final ExamSubjectRepository examSubjectRepository;
    private final StudentExamMarkRepository studentExamMarkRepository;
    private final StudentExamResultRepository studentExamResultRepository;
    private final SubjectRepository subjectRepository;
    private final SchoolRepository schoolRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StudentClassRepository studentClassRepository;
    private final ExamResultCalculator calculator;

    @Override
    @Transactional(readOnly = true)
    public List<ExamRespDto> getExams(Long schoolId, String academicYear, String status) {
        ensureSchoolExists(schoolId);

        List<Exam> exams;
        if (StringUtils.hasText(status)) {
            ExamStatus parsedStatus = parseExamStatus(status);
            exams = examRepository.findBySchoolSchoolIdAndStatusOrderByCreatedAtDescIdDesc(schoolId, parsedStatus);
        } else {
            exams = examRepository.findBySchoolSchoolIdOrderByCreatedAtDescIdDesc(schoolId);
        }

        if (StringUtils.hasText(academicYear)) {
            String targetYear = academicYear.trim();
            exams = exams.stream()
                    .filter(e -> targetYear.equalsIgnoreCase(e.getAcademicYear()))
                    .toList();
        }

        return exams.stream()
                .map(exam -> toExamDto(exam, true))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ExamRespDto getExamById(Long schoolId, Long examId) {
        Exam exam = getExamOrThrow(schoolId, examId);
        return toExamDto(exam, true);
    }

    @Override
    @Transactional
    public ExamRespDto createExam(Long schoolId, ExamReqDto request) {
        School school = schoolRepository.findBySchoolId(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School not found with ID: " + schoolId));

        validateDateRange(request.getStartDate(), request.getEndDate());

        Exam exam = Exam.builder()
                .school(school)
                .name(request.getName().trim())
                .examType(request.getExamType() != null ? request.getExamType() : ExamType.MID_TERM)
                .academicYear(request.getAcademicYear().trim())
                .examDate(request.getExamDate() != null ? request.getExamDate() : request.getStartDate())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .description(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null)
                .status(ExamStatus.DRAFT)
                .build();

        Exam saved = examRepository.save(exam);
        logger.info("Created exam id={} name={} for schoolId={}", saved.getId(), saved.getName(), schoolId);
        return toExamDto(saved, true);
    }

    @Override
    @Transactional
    public ExamRespDto updateExam(Long schoolId, Long examId, ExamReqDto request) {
        Exam exam = getExamOrThrow(schoolId, examId);
        if (exam.getStatus() == ExamStatus.ARCHIVED) {
            throw new BadRequestException("Cannot update an archived exam");
        }
        validateDateRange(request.getStartDate(), request.getEndDate());

        exam.setName(request.getName().trim());
        if (request.getExamType() != null) {
            exam.setExamType(request.getExamType());
        }
        exam.setAcademicYear(request.getAcademicYear().trim());
        exam.setStartDate(request.getStartDate());
        exam.setEndDate(request.getEndDate());
        exam.setExamDate(request.getExamDate() != null ? request.getExamDate() : request.getStartDate());
        exam.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null);

        Exam saved = examRepository.save(exam);
        return toExamDto(saved, true);
    }

    @Override
    @Transactional
    public void deleteExam(Long schoolId, Long examId) {
        Exam exam = getExamOrThrow(schoolId, examId);
        List<ExamClass> classes = examClassRepository.findByExamIdOrderBySchoolClassClassNameAscSchoolClassSectionAsc(examId);

        for (ExamClass ec : classes) {
            if (ec.getStatus() == ExamClassStatus.PUBLISHED) {
                throw new BadRequestException("Cannot delete exam with published class results. Unpublish first.");
            }
            if (studentExamMarkRepository.existsByExamSubjectExamClassId(ec.getId())) {
                throw new BadRequestException("Cannot delete exam because marks have already been entered.");
            }
        }

        for (ExamClass ec : classes) {
            List<ExamSubject> subjects = examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(ec.getId());
            examSubjectRepository.deleteAll(subjects);
        }
        examClassRepository.deleteAll(classes);
        examRepository.delete(exam);
        logger.info("Deleted exam id={} from schoolId={}", examId, schoolId);
    }

    @Override
    @Transactional
    public ExamRespDto assignClasses(Long schoolId, Long examId, ExamClassAssignReqDto request) {
        Exam exam = getExamOrThrow(schoolId, examId);
        if (exam.getStatus() == ExamStatus.ARCHIVED) {
            throw new BadRequestException("Cannot assign classes to an archived exam");
        }

        for (Long classId : request.getClassIds()) {
            if (classId == null) {
                throw new BadRequestException("Class ID cannot be null");
            }
            SchoolClass schoolClass = schoolClassRepository.findById(classId)
                    .orElseThrow(() -> new ResourceNotFoundException("Class not found with ID: " + classId));
            if (!schoolClass.getSchool().getSchoolId().equals(schoolId)) {
                throw new BadRequestException("Class ID " + classId + " does not belong to school ID: " + schoolId);
            }
            if (!examClassRepository.existsByExamIdAndSchoolClassId(examId, classId)) {
                ExamClass ec = ExamClass.builder()
                        .exam(exam)
                        .schoolClass(schoolClass)
                        .status(ExamClassStatus.OPEN)
                        .build();
                examClassRepository.save(ec);
            }
        }

        if (exam.getStatus() == ExamStatus.DRAFT) {
            exam.setStatus(ExamStatus.SCHEDULED);
            examRepository.save(exam);
        }

        return toExamDto(exam, true);
    }

    @Override
    @Transactional
    public void removeExamClass(Long schoolId, Long examId, Long examClassId) {
        ExamClass ec = getExamClassOrThrow(schoolId, examClassId);
        if (!ec.getExam().getId().equals(examId)) {
            throw new BadRequestException("Exam class does not belong to exam ID: " + examId);
        }
        if (ec.getStatus() == ExamClassStatus.PUBLISHED) {
            throw new BadRequestException("Cannot remove a class whose results are published");
        }
        if (studentExamMarkRepository.existsByExamSubjectExamClassId(examClassId)) {
            throw new BadRequestException("Cannot remove class because marks have already been entered");
        }

        List<ExamSubject> subjects = examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(examClassId);
        examSubjectRepository.deleteAll(subjects);
        examClassRepository.delete(ec);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamSubjectRespDto> getExamClassSubjects(Long schoolId, Long examClassId) {
        ExamClass ec = getExamClassOrThrow(schoolId, examClassId);
        long totalStudents = studentClassRepository.countActiveStudentsInClass(ec.getSchoolClass().getId());
        return examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(examClassId)
                .stream()
                .map(subj -> toExamSubjectDto(subj, totalStudents))
                .toList();
    }

    @Override
    @Transactional
    public ExamSubjectRespDto addExamSubject(Long schoolId, Long examClassId, ExamSubjectReqDto request) {
        ExamClass ec = getExamClassOrThrow(schoolId, examClassId);
        if (ec.getStatus() == ExamClassStatus.PUBLISHED) {
            throw new BadRequestException("Cannot add subjects after class results are published");
        }

        Subject subject = subjectRepository.findByIdAndSchoolSchoolId(request.getSubjectId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with ID: " + request.getSubjectId()));
        if (!subject.isActive()) {
            throw new BadRequestException("Selected subject '" + subject.getName() + "' is inactive");
        }
        if (examSubjectRepository.existsByExamClassIdAndSubjectId(examClassId, subject.getId())) {
            throw new ConflictException("Subject '" + subject.getName() + "' is already assigned to this class exam");
        }

        BigDecimal maxMarks = validateAndComputeSubjectMarks(request);
        validateTimeRange(request.getStartTime(), request.getEndTime());

        ExamSubject entity = ExamSubject.builder()
                .examClass(ec)
                .subject(subject)
                .subjectName(subject.getName())
                .subjectCode(subject.getCode())
                .examDate(request.getExamDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .theoryMaxMarks(scale(request.getTheoryMaxMarks()))
                .practicalMaxMarks(scale(request.getPracticalMaxMarks()))
                .maxMarks(maxMarks)
                .passingMarks(scale(request.getPassingMarks()))
                .theoryPassingMarks(scaleNullable(request.getTheoryPassingMarks()))
                .practicalPassingMarks(scaleNullable(request.getPracticalPassingMarks()))
                .marksStatus(MarksEntryStatus.PENDING)
                .build();

        ExamSubject saved = examSubjectRepository.save(entity);
        long totalStudents = studentClassRepository.countActiveStudentsInClass(ec.getSchoolClass().getId());
        return toExamSubjectDto(saved, totalStudents);
    }

    @Override
    @Transactional
    public ExamSubjectRespDto updateExamSubject(Long schoolId, Long examSubjectId, ExamSubjectReqDto request) {
        ExamSubject existing = getExamSubjectOrThrow(schoolId, examSubjectId);
        ExamClass ec = existing.getExamClass();
        if (ec.getStatus() == ExamClassStatus.PUBLISHED) {
            throw new BadRequestException("Cannot edit subject after class results are published");
        }

        BigDecimal newMaxMarks = validateAndComputeSubjectMarks(request);
        validateTimeRange(request.getStartTime(), request.getEndTime());

        if (!existing.getSubject().getId().equals(request.getSubjectId())) {
            Subject newSubject = subjectRepository.findByIdAndSchoolSchoolId(request.getSubjectId(), schoolId)
                    .orElseThrow(() -> new ResourceNotFoundException("Subject not found with ID: " + request.getSubjectId()));
            if (examSubjectRepository.existsByExamClassIdAndSubjectId(ec.getId(), newSubject.getId())) {
                throw new ConflictException("Subject '" + newSubject.getName() + "' is already assigned to this class exam");
            }
            existing.setSubject(newSubject);
            existing.setSubjectName(newSubject.getName());
            existing.setSubjectCode(newSubject.getCode());
        }

        List<StudentExamMark> enteredMarks = studentExamMarkRepository.findByExamSubjectId(examSubjectId);
        for (StudentExamMark mark : enteredMarks) {
            if (mark.getTheoryMarks() != null && mark.getTheoryMarks().compareTo(request.getTheoryMaxMarks()) > 0) {
                throw new BadRequestException("Cannot reduce theory max marks below an already entered student score");
            }
            if (mark.getPracticalMarks() != null && mark.getPracticalMarks().compareTo(request.getPracticalMaxMarks()) > 0) {
                throw new BadRequestException("Cannot reduce practical max marks below an already entered student score");
            }
        }

        existing.setExamDate(request.getExamDate());
        existing.setStartTime(request.getStartTime());
        existing.setEndTime(request.getEndTime());
        existing.setTheoryMaxMarks(scale(request.getTheoryMaxMarks()));
        existing.setPracticalMaxMarks(scale(request.getPracticalMaxMarks()));
        existing.setMaxMarks(newMaxMarks);
        existing.setPassingMarks(scale(request.getPassingMarks()));
        existing.setTheoryPassingMarks(scaleNullable(request.getTheoryPassingMarks()));
        existing.setPracticalPassingMarks(scaleNullable(request.getPracticalPassingMarks()));

        ExamSubject saved = examSubjectRepository.save(existing);
        long totalStudents = studentClassRepository.countActiveStudentsInClass(ec.getSchoolClass().getId());
        return toExamSubjectDto(saved, totalStudents);
    }

    @Override
    @Transactional
    public void deleteExamSubject(Long schoolId, Long examSubjectId) {
        ExamSubject existing = getExamSubjectOrThrow(schoolId, examSubjectId);
        if (existing.getExamClass().getStatus() == ExamClassStatus.PUBLISHED) {
            throw new BadRequestException("Cannot delete subject after class results are published");
        }
        if (existing.getMarksStatus() == MarksEntryStatus.LOCKED) {
            throw new BadRequestException("Cannot delete a locked subject");
        }
        studentExamMarkRepository.deleteByExamSubjectId(examSubjectId);
        examSubjectRepository.delete(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public ExamMarksSheetRespDto getMarksSheet(Long schoolId, Long examSubjectId) {
        ExamSubject subject = getExamSubjectOrThrow(schoolId, examSubjectId);
        ExamClass ec = subject.getExamClass();
        SchoolClass sc = ec.getSchoolClass();

        List<StudentClass> enrollments = studentClassRepository
                .findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(sc.getId());
        Map<Long, StudentExamMark> marksByEnrollmentId = studentExamMarkRepository.findByExamSubjectId(examSubjectId)
                .stream()
                .collect(Collectors.toMap(
                        m -> m.getStudentClass().getId(),
                        Function.identity(),
                        (a, b) -> a
                ));

        List<ExamMarksSheetItemDto> rows = enrollments.stream()
                .map(enrollment -> {
                    Student student = enrollment.getStudent();
                    StudentExamMark mark = marksByEnrollmentId.get(enrollment.getId());
                    return ExamMarksSheetItemDto.builder()
                            .studentClassId(enrollment.getId())
                            .studentId(student.getId())
                            .rollNumber(enrollment.getRollNumber())
                            .studentName(student.getName())
                            .admissionNumber(student.getAdmissionNumber())
                            .attendanceStatus(mark != null ? mark.getAttendanceStatus() : ExamAttendanceStatus.PRESENT)
                            .theoryMarks(mark != null ? mark.getTheoryMarks() : null)
                            .practicalMarks(mark != null ? mark.getPracticalMarks() : null)
                            .totalMarks(mark != null ? mark.getTotalMarks() : null)
                            .remarks(mark != null ? mark.getRemarks() : null)
                            .marked(mark != null)
                            .build();
                })
                .toList();

        return ExamMarksSheetRespDto.builder()
                .examId(ec.getExam().getId())
                .examName(ec.getExam().getName())
                .examClassId(ec.getId())
                .className(sc.getClassName())
                .section(sc.getSection())
                .academicYear(sc.getAcademicYear())
                .examClassStatus(ec.getStatus())
                .examSubjectId(subject.getId())
                .subjectName(subject.getSubjectName())
                .subjectCode(subject.getSubjectCode())
                .theoryMaxMarks(subject.getTheoryMaxMarks())
                .practicalMaxMarks(subject.getPracticalMaxMarks())
                .maxMarks(subject.getMaxMarks())
                .passingMarks(subject.getPassingMarks())
                .theoryPassingMarks(subject.getTheoryPassingMarks())
                .practicalPassingMarks(subject.getPracticalPassingMarks())
                .marksStatus(subject.getMarksStatus())
                .students(rows)
                .build();
    }

    @Override
    @Transactional
    public BulkExamMarksSaveRespDto saveBulkMarks(
            Long schoolId, Long examSubjectId, BulkExamMarksReqDto request, String actor) {
        ExamSubject subject = getExamSubjectOrThrow(schoolId, examSubjectId);
        ExamClass ec = subject.getExamClass();

        if (ec.getStatus() == ExamClassStatus.PUBLISHED) {
            throw new BadRequestException("Cannot edit marks after class results are published");
        }
        if (subject.getMarksStatus() == MarksEntryStatus.LOCKED) {
            throw new BadRequestException("Marks are locked by admin");
        }

        String action = StringUtils.hasText(request.getAction()) ? request.getAction().trim().toUpperCase() : "DRAFT";
        if (!"DRAFT".equals(action) && !"SUBMIT".equals(action)) {
            throw new BadRequestException("Invalid action: must be DRAFT or SUBMIT");
        }

        List<StudentClass> enrollments = studentClassRepository
                .findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(ec.getSchoolClass().getId());
        Map<Long, StudentClass> enrollmentMap = enrollments.stream()
                .collect(Collectors.toMap(StudentClass::getId, Function.identity()));

        Map<Long, StudentExamMark> existingMap = studentExamMarkRepository.findByExamSubjectId(examSubjectId)
                .stream()
                .collect(Collectors.toMap(m -> m.getStudentClass().getId(), Function.identity(), (a, b) -> a));

        int processed = 0;
        for (BulkExamMarksEntryDto entry : request.getEntries()) {
            StudentClass enrollment = enrollmentMap.get(entry.getStudentClassId());
            if (enrollment == null) {
                throw new BadRequestException(
                        "Student enrollment ID " + entry.getStudentClassId() + " does not belong to this class");
            }

            BigDecimal theoryMarks = null;
            BigDecimal practicalMarks = null;
            BigDecimal totalMarks = null;

            if (entry.getAttendanceStatus() == ExamAttendanceStatus.PRESENT) {
                theoryMarks = validateComponentMark(
                        entry.getTheoryMarks(), subject.getTheoryMaxMarks(), "Theory", enrollment.getStudent().getName());
                practicalMarks = validateComponentMark(
                        entry.getPracticalMarks(), subject.getPracticalMaxMarks(), "Practical", enrollment.getStudent().getName());
                totalMarks = theoryMarks.add(practicalMarks);
            }

            StudentExamMark mark = existingMap.get(enrollment.getId());
            if (mark == null) {
                mark = StudentExamMark.builder()
                        .examSubject(subject)
                        .studentClass(enrollment)
                        .enteredBy(actor)
                        .build();
            } else {
                mark.setUpdatedBy(actor);
            }

            mark.setAttendanceStatus(entry.getAttendanceStatus());
            mark.setTheoryMarks(theoryMarks);
            mark.setPracticalMarks(practicalMarks);
            mark.setTotalMarks(totalMarks);
            mark.setRemarks(StringUtils.hasText(entry.getRemarks()) ? entry.getRemarks().trim() : null);

            studentExamMarkRepository.save(mark);
            existingMap.put(enrollment.getId(), mark);
            processed++;
        }

        long enteredCount = existingMap.size();
        long totalStudents = enrollments.size();

        if ("SUBMIT".equals(action)) {
            if (totalStudents == 0) {
                throw new BadRequestException("No active students enrolled in this class");
            }
            if (enteredCount < totalStudents) {
                throw new BadRequestException(
                        "Cannot submit: marks entered for " + enteredCount + " of " + totalStudents + " students");
            }
            subject.setMarksStatus(MarksEntryStatus.SUBMITTED);
            subject.setSubmittedBy(actor);
            subject.setSubmittedAt(LocalDateTime.now());
        } else {
            subject.setMarksStatus(MarksEntryStatus.DRAFT);
        }

        examSubjectRepository.save(subject);
        logger.info("Saved {} marks ({}) for examSubjectId={} by {}", processed, action, examSubjectId, actor);

        return BulkExamMarksSaveRespDto.builder()
                .totalProcessed(processed)
                .marksStatus(subject.getMarksStatus())
                .enteredCount(enteredCount)
                .totalStudents(totalStudents)
                .build();
    }

    @Override
    @Transactional
    public ExamSubjectRespDto reopenSubjectMarks(Long schoolId, Long examSubjectId) {
        ExamSubject subject = getExamSubjectOrThrow(schoolId, examSubjectId);
        ExamClass ec = subject.getExamClass();
        if (ec.getStatus() == ExamClassStatus.PUBLISHED) {
            throw new BadRequestException("Unpublish class results before reopening subject marks");
        }
        subject.setMarksStatus(MarksEntryStatus.DRAFT);
        ExamSubject saved = examSubjectRepository.save(subject);
        long totalStudents = studentClassRepository.countActiveStudentsInClass(ec.getSchoolClass().getId());
        return toExamSubjectDto(saved, totalStudents);
    }

    @Override
    @Transactional(readOnly = true)
    public ExamClassReadinessDto getClassReadiness(Long schoolId, Long examClassId) {
        ExamClass ec = getExamClassOrThrow(schoolId, examClassId);
        return buildReadinessDto(ec);
    }

    @Override
    @Transactional
    public ClassResultSummaryRespDto publishExamClass(Long schoolId, Long examClassId, String actor) {
        ExamClass ec = getExamClassOrThrow(schoolId, examClassId);
        ExamClassReadinessDto readiness = buildReadinessDto(ec);
        if (!readiness.isReadyToPublish()) {
            throw new BadRequestException(String.join("; ", readiness.getBlockingReasons()));
        }

        List<ExamSubject> subjects = examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(examClassId);
        List<StudentClass> enrollments = studentClassRepository
                .findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(ec.getSchoolClass().getId());
        List<StudentExamMark> allMarks = studentExamMarkRepository.findByExamSubjectExamClassId(examClassId);

        Map<Long, Map<Long, StudentExamMark>> marksByEnrollmentAndSubject = new HashMap<>();
        for (StudentExamMark mark : allMarks) {
            marksByEnrollmentAndSubject
                    .computeIfAbsent(mark.getStudentClass().getId(), k -> new HashMap<>())
                    .put(mark.getExamSubject().getId(), mark);
        }

        LocalDateTime now = LocalDateTime.now();

        for (ExamSubject subject : subjects) {
            subject.setMarksStatus(MarksEntryStatus.LOCKED);
            if (subject.getSubmittedAt() == null) {
                subject.setSubmittedAt(now);
                subject.setSubmittedBy(actor);
            }
        }
        examSubjectRepository.saveAll(subjects);

        studentExamResultRepository.deleteByExamClassId(examClassId);
        studentExamResultRepository.flush();

        List<StudentExamResult> computedResults = new ArrayList<>(enrollments.size());
        for (StudentClass enrollment : enrollments) {
            Map<Long, StudentExamMark> studentMarks =
                    marksByEnrollmentAndSubject.getOrDefault(enrollment.getId(), Map.of());

            BigDecimal totalMax = BigDecimal.ZERO;
            BigDecimal totalObtained = BigDecimal.ZERO;
            int failedCount = 0;

            for (ExamSubject subject : subjects) {
                StudentExamMark mark = studentMarks.get(subject.getId());
                if (mark != null && mark.getAttendanceStatus() == ExamAttendanceStatus.EXEMPT) {
                    continue;
                }
                totalMax = totalMax.add(subject.getMaxMarks());
                if (mark != null && mark.getAttendanceStatus() == ExamAttendanceStatus.PRESENT && mark.getTotalMarks() != null) {
                    totalObtained = totalObtained.add(mark.getTotalMarks());
                }
                if (!calculator.isSubjectPassed(subject, mark)) {
                    failedCount++;
                }
            }

            boolean passed = failedCount == 0;
            BigDecimal percentage = calculator.calculatePercentage(totalObtained, totalMax);
            String grade = calculator.gradeFromPercentage(percentage, passed);
            String division = calculator.computeDivision(percentage, passed);

            computedResults.add(StudentExamResult.builder()
                    .examClass(ec)
                    .studentClass(enrollment)
                    .totalMaxMarks(totalMax.setScale(2, RoundingMode.HALF_UP))
                    .totalObtainedMarks(totalObtained.setScale(2, RoundingMode.HALF_UP))
                    .percentage(percentage)
                    .grade(grade)
                    .division(division)
                    .passed(passed)
                    .failedSubjectCount(failedCount)
                    .publishedAt(now)
                    .build());
        }

        assignClassRanks(computedResults);
        studentExamResultRepository.saveAll(computedResults);

        ec.setStatus(ExamClassStatus.PUBLISHED);
        ec.setPublishedAt(now);
        ec.setPublishedBy(actor);
        examClassRepository.save(ec);

        Exam exam = ec.getExam();
        exam.setStatus(ExamStatus.PUBLISHED);
        if (exam.getPublishedAt() == null) {
            exam.setPublishedAt(now);
            exam.setPublishedBy(actor);
        }
        examRepository.save(exam);

        logger.info("Published results for examClassId={} ({} students) by {}", examClassId, computedResults.size(), actor);
        return buildClassResultSummary(ec, subjects, enrollments, marksByEnrollmentAndSubject, computedResults);
    }

    @Override
    @Transactional
    public void unpublishExamClass(Long schoolId, Long examClassId) {
        ExamClass ec = getExamClassOrThrow(schoolId, examClassId);
        if (ec.getStatus() != ExamClassStatus.PUBLISHED) {
            return;
        }

        studentExamResultRepository.deleteByExamClassId(examClassId);
        ec.setStatus(ExamClassStatus.OPEN);
        ec.setPublishedAt(null);
        ec.setPublishedBy(null);
        examClassRepository.save(ec);

        List<ExamSubject> subjects = examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(examClassId);
        for (ExamSubject subject : subjects) {
            if (subject.getMarksStatus() == MarksEntryStatus.LOCKED) {
                subject.setMarksStatus(MarksEntryStatus.SUBMITTED);
            }
        }
        examSubjectRepository.saveAll(subjects);

        Exam exam = ec.getExam();
        boolean anyPublished = !examClassRepository.findByExamIdAndStatus(exam.getId(), ExamClassStatus.PUBLISHED).isEmpty();
        if (!anyPublished) {
            exam.setStatus(ExamStatus.SCHEDULED);
            exam.setPublishedAt(null);
            exam.setPublishedBy(null);
            examRepository.save(exam);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ClassResultSummaryRespDto getClassResults(Long schoolId, Long examClassId) {
        ExamClass ec = getExamClassOrThrow(schoolId, examClassId);
        List<ExamSubject> subjects = examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(examClassId);
        List<StudentClass> enrollments = studentClassRepository
                .findBySchoolClassIdAndActiveIsTrueOrderByRollNumberAsc(ec.getSchoolClass().getId());
        List<StudentExamMark> allMarks = studentExamMarkRepository.findByExamSubjectExamClassId(examClassId);

        Map<Long, Map<Long, StudentExamMark>> marksByEnrollmentAndSubject = new HashMap<>();
        for (StudentExamMark mark : allMarks) {
            marksByEnrollmentAndSubject
                    .computeIfAbsent(mark.getStudentClass().getId(), k -> new HashMap<>())
                    .put(mark.getExamSubject().getId(), mark);
        }

        List<StudentExamResult> results;
        if (ec.getStatus() == ExamClassStatus.PUBLISHED) {
            results = studentExamResultRepository.findByExamClassIdOrderByRankInClassAscStudentClassRollNumberAsc(examClassId);
        } else {
            results = computeProvisionalResults(ec, subjects, enrollments, marksByEnrollmentAndSubject);
        }

        return buildClassResultSummary(ec, subjects, enrollments, marksByEnrollmentAndSubject, results);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamScheduleItemDto> getExamSchedule(Long schoolId) {
        ensureSchoolExists(schoolId);
        return examSubjectRepository
                .findByExamClassExamSchoolSchoolIdAndExamDateIsNotNullOrderByExamDateAscStartTimeAsc(schoolId)
                .stream()
                .filter(subj -> {
                    ExamStatus st = subj.getExamClass().getExam().getStatus();
                    return st == ExamStatus.SCHEDULED || st == ExamStatus.PUBLISHED;
                })
                .map(subj -> {
                    ExamClass ec = subj.getExamClass();
                    Exam exam = ec.getExam();
                    SchoolClass sc = ec.getSchoolClass();
                    return ExamScheduleItemDto.builder()
                            .examId(exam.getId())
                            .examName(exam.getName())
                            .examType(exam.getExamType())
                            .academicYear(exam.getAcademicYear())
                            .examClassId(ec.getId())
                            .className(sc.getClassName())
                            .section(sc.getSection())
                            .examSubjectId(subj.getId())
                            .subjectName(subj.getSubjectName())
                            .subjectCode(subj.getSubjectCode())
                            .examDate(subj.getExamDate())
                            .startTime(subj.getStartTime())
                            .endTime(subj.getEndTime())
                            .theoryMaxMarks(subj.getTheoryMaxMarks())
                            .practicalMaxMarks(subj.getPracticalMaxMarks())
                            .maxMarks(subj.getMaxMarks())
                            .passingMarks(subj.getPassingMarks())
                            .build();
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublishedExamOptionDto> getPublishedExams(Long schoolId) {
        ensureSchoolExists(schoolId);
        List<ExamClass> publishedClasses = examClassRepository
                .findByExamSchoolSchoolIdAndStatusOrderByExamPublishedAtDesc(schoolId, ExamClassStatus.PUBLISHED);

        Map<Long, PublishedExamOptionDto> grouped = new LinkedHashMap<>();
        for (ExamClass ec : publishedClasses) {
            Exam exam = ec.getExam();
            SchoolClass sc = ec.getSchoolClass();
            PublishedExamOptionDto option = grouped.computeIfAbsent(exam.getId(), id ->
                    PublishedExamOptionDto.builder()
                            .examId(exam.getId())
                            .examName(exam.getName())
                            .examType(exam.getExamType())
                            .academicYear(exam.getAcademicYear())
                            .publishedAt(exam.getPublishedAt())
                            .publishedClasses(new ArrayList<>())
                            .build()
            );
            option.getPublishedClasses().add(
                    PublishedExamOptionDto.PublishedClassOptionDto.builder()
                            .examClassId(ec.getId())
                            .schoolClassId(sc.getId())
                            .className(sc.getClassName())
                            .section(sc.getSection())
                            .build()
            );
        }
        return new ArrayList<>(grouped.values());
    }

    @Override
    @Transactional(readOnly = true)
    public StudentMarksheetRespDto lookupPublishedResult(Long schoolId, PortalResultLookupReqDto request) {
        ensureSchoolExists(schoolId);

        StudentExamResult result = studentExamResultRepository
                .findPublishedResultByExamAndAdmissionNumberAndDob(
                        schoolId,
                        request.getExamId(),
                        request.getAdmissionNumber().trim(),
                        request.getDateOfBirth()
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Published result not found. Please check your Admission Number and Date of Birth."));

        ExamClass ec = result.getExamClass();
        List<ExamSubject> subjects = examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(ec.getId());
        Map<Long, StudentExamMark> studentMarks = studentExamMarkRepository.findByExamSubjectExamClassId(ec.getId())
                .stream()
                .filter(m -> m.getStudentClass().getId().equals(result.getStudentClass().getId()))
                .collect(Collectors.toMap(m -> m.getExamSubject().getId(), Function.identity(), (a, b) -> a));

        return toStudentMarksheetDto(ec, result.getStudentClass(), subjects, studentMarks, result);
    }

    // ────────────────────────────────────────────────
    //  Internal Helpers
    // ────────────────────────────────────────────────

    private void ensureSchoolExists(Long schoolId) {
        if (!schoolRepository.existsBySchoolId(schoolId)) {
            throw new ResourceNotFoundException("School not found with ID: " + schoolId);
        }
    }

    private Exam getExamOrThrow(Long schoolId, Long examId) {
        return examRepository.findByIdAndSchoolSchoolId(examId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam not found with ID: " + examId));
    }

    private ExamClass getExamClassOrThrow(Long schoolId, Long examClassId) {
        return examClassRepository.findByIdAndExamSchoolSchoolId(examClassId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam class assignment not found with ID: " + examClassId));
    }

    private ExamSubject getExamSubjectOrThrow(Long schoolId, Long examSubjectId) {
        return examSubjectRepository.findByIdAndExamClassExamSchoolSchoolId(examSubjectId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam subject not found with ID: " + examSubjectId));
    }

    private ExamStatus parseExamStatus(String raw) {
        try {
            return ExamStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid exam status: " + raw);
        }
    }

    private void validateDateRange(java.time.LocalDate start, java.time.LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new BadRequestException("End date cannot be before start date");
        }
    }

    private void validateTimeRange(java.time.LocalTime start, java.time.LocalTime end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new BadRequestException("End time cannot be before start time");
        }
    }

    private BigDecimal validateAndComputeSubjectMarks(ExamSubjectReqDto request) {
        BigDecimal theoryMax = scale(request.getTheoryMaxMarks());
        BigDecimal practicalMax = scale(request.getPracticalMaxMarks());
        BigDecimal maxMarks = theoryMax.add(practicalMax);

        if (maxMarks.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Sum of theory and practical max marks must be greater than 0");
        }
        if (request.getPassingMarks().compareTo(maxMarks) > 0) {
            throw new BadRequestException("Passing marks cannot exceed total max marks (" + maxMarks + ")");
        }
        if (request.getTheoryPassingMarks() != null && request.getTheoryPassingMarks().compareTo(theoryMax) > 0) {
            throw new BadRequestException("Theory passing marks cannot exceed theory max marks (" + theoryMax + ")");
        }
        if (request.getPracticalPassingMarks() != null && request.getPracticalPassingMarks().compareTo(practicalMax) > 0) {
            throw new BadRequestException("Practical passing marks cannot exceed practical max marks (" + practicalMax + ")");
        }
        return maxMarks;
    }

    private BigDecimal validateComponentMark(
            BigDecimal value, BigDecimal maxAllowed, String label, String studentName) {
        BigDecimal safeMax = maxAllowed != null ? maxAllowed : BigDecimal.ZERO;
        if (safeMax.compareTo(BigDecimal.ZERO) == 0) {
            if (value != null && value.compareTo(BigDecimal.ZERO) != 0) {
                throw new BadRequestException(label + " marks must be 0 for " + studentName + " because " + label + " max marks is 0");
            }
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (value == null) {
            throw new BadRequestException(label + " marks required for present student: " + studentName);
        }
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(safeMax) > 0) {
            throw new BadRequestException(
                    label + " marks for " + studentName + " must be between 0 and " + safeMax);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal scale(BigDecimal val) {
        return (val != null ? val : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal scaleNullable(BigDecimal val) {
        return val != null ? val.setScale(2, RoundingMode.HALF_UP) : null;
    }

    private ExamClassReadinessDto buildReadinessDto(ExamClass ec) {
        long totalStudents = studentClassRepository.countActiveStudentsInClass(ec.getSchoolClass().getId());
        List<ExamSubject> subjects = examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(ec.getId());
        List<ExamSubjectRespDto> subjectDtos = subjects.stream()
                .map(s -> toExamSubjectDto(s, totalStudents))
                .toList();

        List<String> blockingReasons = new ArrayList<>();
        if (subjects.isEmpty()) {
            blockingReasons.add("No subjects assigned to this class exam");
        }
        if (totalStudents == 0) {
            blockingReasons.add("No active students enrolled in this class");
        }
        for (ExamSubjectRespDto dto : subjectDtos) {
            if (dto.getEnteredCount() < totalStudents) {
                blockingReasons.add(dto.getSubjectName() + ": marks entered for "
                        + dto.getEnteredCount() + "/" + totalStudents + " students");
            }
        }

        return ExamClassReadinessDto.builder()
                .examClassId(ec.getId())
                .examId(ec.getExam().getId())
                .examName(ec.getExam().getName())
                .className(ec.getSchoolClass().getClassName())
                .section(ec.getSchoolClass().getSection())
                .academicYear(ec.getSchoolClass().getAcademicYear())
                .status(ec.getStatus())
                .totalStudents(totalStudents)
                .readyToPublish(blockingReasons.isEmpty())
                .blockingReasons(blockingReasons)
                .subjects(subjectDtos)
                .build();
    }

    private List<StudentExamResult> computeProvisionalResults(
            ExamClass ec,
            List<ExamSubject> subjects,
            List<StudentClass> enrollments,
            Map<Long, Map<Long, StudentExamMark>> marksByEnrollmentAndSubject) {

        List<StudentExamResult> provisional = new ArrayList<>(enrollments.size());
        for (StudentClass enrollment : enrollments) {
            Map<Long, StudentExamMark> studentMarks =
                    marksByEnrollmentAndSubject.getOrDefault(enrollment.getId(), Map.of());

            BigDecimal totalMax = BigDecimal.ZERO;
            BigDecimal totalObtained = BigDecimal.ZERO;
            int failedCount = 0;

            for (ExamSubject subject : subjects) {
                StudentExamMark mark = studentMarks.get(subject.getId());
                if (mark != null && mark.getAttendanceStatus() == ExamAttendanceStatus.EXEMPT) {
                    continue;
                }
                totalMax = totalMax.add(subject.getMaxMarks());
                if (mark != null && mark.getAttendanceStatus() == ExamAttendanceStatus.PRESENT && mark.getTotalMarks() != null) {
                    totalObtained = totalObtained.add(mark.getTotalMarks());
                }
                if (!calculator.isSubjectPassed(subject, mark)) {
                    failedCount++;
                }
            }

            boolean passed = !subjects.isEmpty() && failedCount == 0;
            BigDecimal percentage = calculator.calculatePercentage(totalObtained, totalMax);
            provisional.add(StudentExamResult.builder()
                    .examClass(ec)
                    .studentClass(enrollment)
                    .totalMaxMarks(totalMax.setScale(2, RoundingMode.HALF_UP))
                    .totalObtainedMarks(totalObtained.setScale(2, RoundingMode.HALF_UP))
                    .percentage(percentage)
                    .grade(calculator.gradeFromPercentage(percentage, passed))
                    .division(calculator.computeDivision(percentage, passed))
                    .passed(passed)
                    .failedSubjectCount(failedCount)
                    .build());
        }
        assignClassRanks(provisional);
        return provisional;
    }

    private void assignClassRanks(List<StudentExamResult> results) {
        List<StudentExamResult> passedStudents = results.stream()
                .filter(StudentExamResult::isPassed)
                .sorted(Comparator.comparing(StudentExamResult::getTotalObtainedMarks).reversed())
                .toList();

        int position = 0;
        int currentRank = 0;
        BigDecimal previousScore = null;
        for (StudentExamResult res : passedStudents) {
            position++;
            if (previousScore == null || res.getTotalObtainedMarks().compareTo(previousScore) != 0) {
                currentRank = position;
                previousScore = res.getTotalObtainedMarks();
            }
            res.setRankInClass(currentRank);
        }
    }

    private ClassResultSummaryRespDto buildClassResultSummary(
            ExamClass ec,
            List<ExamSubject> subjects,
            List<StudentClass> enrollments,
            Map<Long, Map<Long, StudentExamMark>> marksByEnrollmentAndSubject,
            List<StudentExamResult> results) {

        Map<Long, StudentExamResult> resultByEnrollment = results.stream()
                .collect(Collectors.toMap(r -> r.getStudentClass().getId(), Function.identity(), (a, b) -> a));

        List<StudentMarksheetRespDto> marksheets = enrollments.stream()
                .map(enrollment -> {
                    StudentExamResult res = resultByEnrollment.get(enrollment.getId());
                    Map<Long, StudentExamMark> studentMarks =
                            marksByEnrollmentAndSubject.getOrDefault(enrollment.getId(), Map.of());
                    return toStudentMarksheetDto(ec, enrollment, subjects, studentMarks, res);
                })
                .sorted(Comparator
                        .comparing(StudentMarksheetRespDto::getRankInClass, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(m -> m.getRollNumber() != null ? m.getRollNumber() : ""))
                .toList();

        int totalStudents = marksheets.size();
        int passedStudents = (int) marksheets.stream().filter(StudentMarksheetRespDto::isPassed).count();
        int failedStudents = totalStudents - passedStudents;

        BigDecimal passPct = totalStudents > 0
                ? BigDecimal.valueOf(passedStudents * 100.0 / totalStudents).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal highestPct = marksheets.stream()
                .map(StudentMarksheetRespDto::getPercentage)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

        BigDecimal avgPct = totalStudents > 0
                ? marksheets.stream()
                .map(StudentMarksheetRespDto::getPercentage)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(totalStudents), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        Map<String, Long> gradeDist = new LinkedHashMap<>();
        for (String g : List.of("A+", "A", "B+", "B", "C", "D", "F")) {
            gradeDist.put(g, 0L);
        }
        for (StudentMarksheetRespDto m : marksheets) {
            if (m.getGrade() != null) {
                gradeDist.merge(m.getGrade(), 1L, Long::sum);
            }
        }

        return ClassResultSummaryRespDto.builder()
                .examClassId(ec.getId())
                .examId(ec.getExam().getId())
                .examName(ec.getExam().getName())
                .academicYear(ec.getExam().getAcademicYear())
                .className(ec.getSchoolClass().getClassName())
                .section(ec.getSchoolClass().getSection())
                .status(ec.getStatus())
                .publishedAt(ec.getPublishedAt())
                .totalStudents(totalStudents)
                .appearedStudents(totalStudents)
                .passedStudents(passedStudents)
                .failedStudents(failedStudents)
                .passPercentage(passPct)
                .highestPercentage(highestPct)
                .averagePercentage(avgPct)
                .gradeDistribution(gradeDist)
                .results(marksheets)
                .build();
    }

    private StudentMarksheetRespDto toStudentMarksheetDto(
            ExamClass ec,
            StudentClass enrollment,
            List<ExamSubject> subjects,
            Map<Long, StudentExamMark> studentMarks,
            StudentExamResult summary) {

        Exam exam = ec.getExam();
        School school = exam.getSchool();
        SchoolClass sc = ec.getSchoolClass();
        Student student = enrollment.getStudent();

        List<SubjectMarkResultDto> subjectResults = subjects.stream()
                .map(subj -> {
                    StudentExamMark mark = studentMarks.get(subj.getId());
                    boolean passed = calculator.isSubjectPassed(subj, mark);
                    String grade = calculator.computeSubjectGrade(subj, mark, passed);
                    return SubjectMarkResultDto.builder()
                            .examSubjectId(subj.getId())
                            .subjectName(subj.getSubjectName())
                            .subjectCode(subj.getSubjectCode())
                            .attendanceStatus(mark != null ? mark.getAttendanceStatus() : null)
                            .theoryMaxMarks(subj.getTheoryMaxMarks())
                            .practicalMaxMarks(subj.getPracticalMaxMarks())
                            .maxMarks(subj.getMaxMarks())
                            .passingMarks(subj.getPassingMarks())
                            .theoryPassingMarks(subj.getTheoryPassingMarks())
                            .practicalPassingMarks(subj.getPracticalPassingMarks())
                            .theoryMarks(mark != null ? mark.getTheoryMarks() : null)
                            .practicalMarks(mark != null ? mark.getPracticalMarks() : null)
                            .totalMarks(mark != null ? mark.getTotalMarks() : null)
                            .grade(grade)
                            .passed(passed)
                            .build();
                })
                .toList();

        return StudentMarksheetRespDto.builder()
                .schoolId(school.getSchoolId())
                .schoolName(school.getSchoolName())
                .schoolAddress(school.getAddress())
                .examId(exam.getId())
                .examName(exam.getName())
                .examType(exam.getExamType())
                .academicYear(exam.getAcademicYear())
                .examClassId(ec.getId())
                .className(sc.getClassName())
                .section(sc.getSection())
                .studentId(student.getId())
                .studentName(student.getName())
                .fatherName(student.getFatherName())
                .motherName(student.getMotherName())
                .admissionNumber(student.getAdmissionNumber())
                .rollNumber(enrollment.getRollNumber())
                .dateOfBirth(student.getDateOfBirth())
                .totalMaxMarks(summary != null ? summary.getTotalMaxMarks() : BigDecimal.ZERO)
                .totalObtainedMarks(summary != null ? summary.getTotalObtainedMarks() : BigDecimal.ZERO)
                .percentage(summary != null ? summary.getPercentage() : BigDecimal.ZERO)
                .grade(summary != null ? summary.getGrade() : "F")
                .division(summary != null ? summary.getDivision() : "Fail")
                .passed(summary != null && summary.isPassed())
                .failedSubjectCount(summary != null ? summary.getFailedSubjectCount() : subjects.size())
                .rankInClass(summary != null ? summary.getRankInClass() : null)
                .publishedAt(summary != null ? summary.getPublishedAt() : ec.getPublishedAt())
                .subjects(subjectResults)
                .build();
    }

    private ExamRespDto toExamDto(Exam exam, boolean includeClasses) {
        List<ExamClass> examClasses = examClassRepository
                .findByExamIdOrderBySchoolClassClassNameAscSchoolClassSectionAsc(exam.getId());
        int publishedCount = (int) examClasses.stream()
                .filter(ec -> ec.getStatus() == ExamClassStatus.PUBLISHED)
                .count();

        List<ExamClassRespDto> classDtos = includeClasses
                ? examClasses.stream().map(this::toExamClassDto).toList()
                : null;

        return ExamRespDto.builder()
                .id(exam.getId())
                .schoolId(exam.getSchool().getSchoolId())
                .name(exam.getName())
                .examType(exam.getExamType())
                .academicYear(exam.getAcademicYear())
                .examDate(exam.getExamDate())
                .startDate(exam.getStartDate())
                .endDate(exam.getEndDate())
                .description(exam.getDescription())
                .status(exam.getStatus())
                .publishedAt(exam.getPublishedAt())
                .publishedBy(exam.getPublishedBy())
                .classCount(examClasses.size())
                .publishedClassCount(publishedCount)
                .classes(classDtos)
                .createdAt(exam.getCreatedAt())
                .build();
    }

    private ExamClassRespDto toExamClassDto(ExamClass ec) {
        SchoolClass sc = ec.getSchoolClass();
        long totalStudents = studentClassRepository.countActiveStudentsInClass(sc.getId());
        List<ExamSubject> subjects = examSubjectRepository.findByExamClassIdOrderByExamDateAscIdAsc(ec.getId());
        BigDecimal totalMax = subjects.stream()
                .map(ExamSubject::getMaxMarks)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ExamClassRespDto.builder()
                .id(ec.getId())
                .examId(ec.getExam().getId())
                .examName(ec.getExam().getName())
                .schoolClassId(sc.getId())
                .className(sc.getClassName())
                .section(sc.getSection())
                .academicYear(sc.getAcademicYear())
                .status(ec.getStatus())
                .subjectCount(subjects.size())
                .totalMaxMarks(totalMax)
                .publishedAt(ec.getPublishedAt())
                .publishedBy(ec.getPublishedBy())
                .subjects(subjects.stream().map(s -> toExamSubjectDto(s, totalStudents)).toList())
                .build();
    }

    private ExamSubjectRespDto toExamSubjectDto(ExamSubject subj, long totalStudents) {
        long enteredCount = studentExamMarkRepository.countByExamSubjectId(subj.getId());
        return ExamSubjectRespDto.builder()
                .id(subj.getId())
                .examClassId(subj.getExamClass().getId())
                .subjectId(subj.getSubject().getId())
                .subjectName(subj.getSubjectName())
                .subjectCode(subj.getSubjectCode())
                .examDate(subj.getExamDate())
                .startTime(subj.getStartTime())
                .endTime(subj.getEndTime())
                .theoryMaxMarks(subj.getTheoryMaxMarks())
                .practicalMaxMarks(subj.getPracticalMaxMarks())
                .maxMarks(subj.getMaxMarks())
                .passingMarks(subj.getPassingMarks())
                .theoryPassingMarks(subj.getTheoryPassingMarks())
                .practicalPassingMarks(subj.getPracticalPassingMarks())
                .marksStatus(subj.getMarksStatus())
                .submittedBy(subj.getSubmittedBy())
                .submittedAt(subj.getSubmittedAt())
                .enteredCount(enteredCount)
                .totalStudents(totalStudents)
                .build();
    }
}
