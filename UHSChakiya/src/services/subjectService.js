import apiClient from '../api/apiClient';
import { DEFAULT_SCHOOL_ID } from '../constants/config';

const basePath = (schoolId = DEFAULT_SCHOOL_ID) =>
  `/schools/${schoolId || DEFAULT_SCHOOL_ID}/subjects`;

export const getSubjects = async (
  schoolId = DEFAULT_SCHOOL_ID,
  activeOnly = false
) => {
  const res = await apiClient.get(basePath(schoolId), {
    params: { activeOnly },
  });
  return res.data?.data ?? [];
};

export const createSubject = async (
  schoolId = DEFAULT_SCHOOL_ID,
  payload
) => {
  const res = await apiClient.post(basePath(schoolId), payload);
  return res.data?.data ?? null;
};

export const updateSubject = async (
  schoolId = DEFAULT_SCHOOL_ID,
  subjectId,
  payload
) => {
  const res = await apiClient.put(`${basePath(schoolId)}/${subjectId}`, payload);
  return res.data?.data ?? null;
};

export const toggleSubjectActive = async (
  schoolId = DEFAULT_SCHOOL_ID,
  subjectId
) => {
  const res = await apiClient.patch(
    `${basePath(schoolId)}/${subjectId}/toggle-active`
  );
  return res.data?.data ?? null;
};

export const deleteSubject = async (
  schoolId = DEFAULT_SCHOOL_ID,
  subjectId
) => {
  const res = await apiClient.delete(`${basePath(schoolId)}/${subjectId}`);
  return res.data;
};
