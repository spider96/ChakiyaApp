jest.mock('../src/api/apiClient', () => ({
  get: jest.fn(),
  post: jest.fn(),
  put: jest.fn(),
  patch: jest.fn(),
  delete: jest.fn(),
}));

import apiClient from '../src/api/apiClient';
import {
  getSubjects,
  createSubject,
  toggleSubjectActive,
} from '../src/services/subjectService';
import {
  createExam,
  assignClassesToExam,
  addExamSubject,
  saveBulkExamMarks,
  publishExamClass,
  getPublishedExams,
  lookupPublishedResult,
} from '../src/services/examService';

describe('subjectService & examService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('manages school master subjects', async () => {
    apiClient.get.mockResolvedValue({ data: { data: [{ id: 1, name: 'Physics' }] } });
    apiClient.post.mockResolvedValue({ data: { data: { id: 2, name: 'Chemistry' } } });
    apiClient.patch.mockResolvedValue({ data: { data: { id: 2, active: false } } });

    const list = await getSubjects(2, true);
    const created = await createSubject(2, { name: 'Chemistry', code: 'CHEM' });
    const toggled = await toggleSubjectActive(2, 2);

    expect(apiClient.get).toHaveBeenCalledWith('/schools/2/subjects', {
      params: { activeOnly: true },
    });
    expect(apiClient.post).toHaveBeenCalledWith('/schools/2/subjects', {
      name: 'Chemistry',
      code: 'CHEM',
    });
    expect(apiClient.patch).toHaveBeenCalledWith(
      '/schools/2/subjects/2/toggle-active'
    );
    expect(list).toHaveLength(1);
    expect(created.name).toBe('Chemistry');
    expect(toggled.active).toBe(false);
  });

  it('runs admin exam creation, class assignment, subject setup, marks upload, and publish', async () => {
    apiClient.post
      .mockResolvedValueOnce({ data: { data: { id: 10, name: 'Final' } } })
      .mockResolvedValueOnce({ data: { data: { id: 10, classCount: 1 } } })
      .mockResolvedValueOnce({ data: { data: { id: 30, theoryMaxMarks: 70, practicalMaxMarks: 30 } } })
      .mockResolvedValueOnce({ data: { data: { totalProcessed: 1, marksStatus: 'SUBMITTED' } } })
      .mockResolvedValueOnce({ data: { data: { status: 'PUBLISHED' } } });

    const exam = await createExam(2, { name: 'Final', academicYear: '2026-2027' });
    await assignClassesToExam(2, 10, [5]);
    const subj = await addExamSubject(2, 20, {
      subjectId: 1,
      theoryMaxMarks: 70,
      practicalMaxMarks: 30,
      passingMarks: 33,
    });
    const savedMarks = await saveBulkExamMarks(2, 30, 'SUBMIT', [
      {
        studentClassId: 100,
        attendanceStatus: 'PRESENT',
        theoryMarks: 55,
        practicalMarks: 25,
      },
    ]);
    const published = await publishExamClass(2, 20);

    expect(exam.id).toBe(10);
    expect(subj.practicalMaxMarks).toBe(30);
    expect(savedMarks.marksStatus).toBe('SUBMITTED');
    expect(published.status).toBe('PUBLISHED');
  });

  it('fetches published exams and looks up guest result by admissionNumber and DOB', async () => {
    apiClient.get.mockResolvedValue({ data: { data: [{ examId: 10, examName: 'Final' }] } });
    apiClient.post.mockResolvedValue({
      data: { data: { studentName: 'Aarav', admissionNumber: 'ADM-1', passed: true } },
    });

    const exams = await getPublishedExams(2);
    const marksheet = await lookupPublishedResult(2, {
      examId: 10,
      admissionNumber: 'ADM-1',
      dateOfBirth: '2010-05-10',
    });

    expect(apiClient.get).toHaveBeenCalledWith('/schools/2/results/published');
    expect(apiClient.post).toHaveBeenCalledWith('/schools/2/results/lookup', {
      examId: 10,
      admissionNumber: 'ADM-1',
      dateOfBirth: '2010-05-10',
    });
    expect(exams).toHaveLength(1);
    expect(marksheet.passed).toBe(true);
  });
});
