import apiClient from '../api/apiClient';
import { DEFAULT_SCHOOL_ID } from '../constants/config';

const sid = (schoolId) => schoolId || DEFAULT_SCHOOL_ID;
const examsBase = (schoolId) => `/schools/${sid(schoolId)}/exams`;
const resultsBase = (schoolId) => `/schools/${sid(schoolId)}/results`;

export const getExams = async (schoolId = DEFAULT_SCHOOL_ID, params = {}) => {
  const res = await apiClient.get(examsBase(schoolId), { params });
  return res.data?.data ?? [];
};

export const getExamDetails = async (schoolId = DEFAULT_SCHOOL_ID, examId) => {
  const res = await apiClient.get(`${examsBase(schoolId)}/${examId}`);
  return res.data?.data ?? null;
};

export const createExam = async (schoolId = DEFAULT_SCHOOL_ID, payload) => {
  const res = await apiClient.post(examsBase(schoolId), payload);
  return res.data?.data ?? null;
};

export const updateExam = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examId,
  payload
) => {
  const res = await apiClient.put(`${examsBase(schoolId)}/${examId}`, payload);
  return res.data?.data ?? null;
};

export const deleteExam = async (schoolId = DEFAULT_SCHOOL_ID, examId) => {
  const res = await apiClient.delete(`${examsBase(schoolId)}/${examId}`);
  return res.data;
};

export const assignClassesToExam = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examId,
  classIds
) => {
  const res = await apiClient.post(`${examsBase(schoolId)}/${examId}/classes`, {
    classIds,
  });
  return res.data?.data ?? null;
};

export const removeExamClass = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examId,
  examClassId
) => {
  const res = await apiClient.delete(
    `${examsBase(schoolId)}/${examId}/classes/${examClassId}`
  );
  return res.data;
};

export const getExamClassSubjects = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examClassId
) => {
  const res = await apiClient.get(
    `${examsBase(schoolId)}/classes/${examClassId}/subjects`
  );
  return res.data?.data ?? [];
};

export const addExamSubject = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examClassId,
  payload
) => {
  const res = await apiClient.post(
    `${examsBase(schoolId)}/classes/${examClassId}/subjects`,
    payload
  );
  return res.data?.data ?? null;
};

export const updateExamSubject = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examSubjectId,
  payload
) => {
  const res = await apiClient.put(
    `${examsBase(schoolId)}/subjects/${examSubjectId}`,
    payload
  );
  return res.data?.data ?? null;
};

export const deleteExamSubject = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examSubjectId
) => {
  const res = await apiClient.delete(
    `${examsBase(schoolId)}/subjects/${examSubjectId}`
  );
  return res.data;
};

export const getExamMarksSheet = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examSubjectId
) => {
  const res = await apiClient.get(
    `${examsBase(schoolId)}/subjects/${examSubjectId}/marks-sheet`
  );
  return res.data?.data ?? null;
};

export const saveBulkExamMarks = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examSubjectId,
  action,
  entries
) => {
  const res = await apiClient.post(
    `${examsBase(schoolId)}/subjects/${examSubjectId}/marks/bulk`,
    { action, entries }
  );
  return res.data?.data ?? null;
};

export const reopenExamSubjectMarks = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examSubjectId
) => {
  const res = await apiClient.post(
    `${examsBase(schoolId)}/subjects/${examSubjectId}/reopen`
  );
  return res.data?.data ?? null;
};

export const getExamClassReadiness = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examClassId
) => {
  const res = await apiClient.get(
    `${examsBase(schoolId)}/classes/${examClassId}/readiness`
  );
  return res.data?.data ?? null;
};

export const publishExamClass = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examClassId
) => {
  const res = await apiClient.post(
    `${examsBase(schoolId)}/classes/${examClassId}/publish`
  );
  return res.data?.data ?? null;
};

export const unpublishExamClass = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examClassId
) => {
  const res = await apiClient.post(
    `${examsBase(schoolId)}/classes/${examClassId}/unpublish`
  );
  return res.data;
};

export const getClassExamResults = async (
  schoolId = DEFAULT_SCHOOL_ID,
  examClassId
) => {
  const res = await apiClient.get(
    `${examsBase(schoolId)}/classes/${examClassId}/results`
  );
  return res.data?.data ?? null;
};

export const getExamSchedule = async (schoolId = DEFAULT_SCHOOL_ID) => {
  const res = await apiClient.get(`${examsBase(schoolId)}/schedule`);
  return res.data?.data ?? [];
};

export const getPublishedExams = async (schoolId = DEFAULT_SCHOOL_ID) => {
  const res = await apiClient.get(`${resultsBase(schoolId)}/published`);
  return res.data?.data ?? [];
};

export const lookupPublishedResult = async (
  schoolId = DEFAULT_SCHOOL_ID,
  { examId, admissionNumber, dateOfBirth }
) => {
  const res = await apiClient.post(`${resultsBase(schoolId)}/lookup`, {
    examId,
    admissionNumber,
    dateOfBirth,
  });
  return res.data?.data ?? null;
};
