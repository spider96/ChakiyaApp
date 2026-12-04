import { useCallback, useContext } from 'react';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import apiClient from '../api/apiClient';

const sanitizeStudentPayload = (payload, schoolId) => {
  const cleaned = { schoolId };
  Object.keys(payload).forEach((key) => {
    const val = payload[key];
    if (typeof val === 'string') {
      const trimmed = val.trim();
      cleaned[key] = trimmed === '' ? null : trimmed;
    } else if (val !== undefined) {
      cleaned[key] = val;
    }
  });
  cleaned.schoolId = schoolId;
  return cleaned;
};

export default function useSchoolStudents() {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);
  const baseUrl = `/students/${schoolId}`;
  const enrollmentBaseUrl = `/v1/schools/${schoolId}/enrollments`;

  const getStudents = useCallback(
    async (status = 'ACTIVE') => {
      const res = await apiClient.get(baseUrl, { params: { status } });
      return res.data?.data ?? [];
    },
    [baseUrl]
  );

  const getStudentById = useCallback(
    async (studentId) => {
      const res = await apiClient.get(`${baseUrl}/${studentId}`);
      return res.data?.data ?? null;
    },
    [baseUrl]
  );

  const addStudent = useCallback(
    async (studentData) => {
      const res = await apiClient.post(
        baseUrl,
        sanitizeStudentPayload(studentData, schoolId)
      );
      return res.data?.data ?? res.data;
    },
    [baseUrl, schoolId]
  );

  const updateStudent = useCallback(
    async (studentId, studentData) => {
      if (!studentId) {
        throw new Error('Cannot update student — missing studentId');
      }
      const res = await apiClient.put(
        `${baseUrl}/${studentId}`,
        sanitizeStudentPayload(studentData, schoolId)
      );
      return res.data?.data ?? res.data;
    },
    [baseUrl, schoolId]
  );

  const softDeleteStudent = useCallback(
    async (studentId) => {
      const res = await apiClient.delete(`${baseUrl}/${studentId}`);
      return res.data;
    },
    [baseUrl]
  );

  const restoreStudent = useCallback(
    async (studentId) => {
      const res = await apiClient.patch(`${baseUrl}/${studentId}/restore`);
      return res.data?.data ?? res.data;
    },
    [baseUrl]
  );

  const hardDeleteStudent = useCallback(
    async (studentId) => {
      const res = await apiClient.delete(`${baseUrl}/${studentId}/permanent`);
      return res.data;
    },
    [baseUrl]
  );

  const enrollStudent = useCallback(
    async (enrollmentData) => {
      const res = await apiClient.post(enrollmentBaseUrl, enrollmentData);
      return res.data?.data ?? res.data;
    },
    [enrollmentBaseUrl]
  );

  const updateStudentRollNumber = useCallback(
    async (enrollmentId, rollNumber) => {
      const res = await apiClient.patch(
        `${enrollmentBaseUrl}/${enrollmentId}/roll-number`,
        String(rollNumber).trim(),
        { headers: { 'Content-Type': 'text/plain' } }
      );
      return res.data?.data ?? res.data;
    },
    [enrollmentBaseUrl]
  );

  const promoteStudentEnrollment = useCallback(
    async (enrollmentId, newEnrollmentData) => {
      const res = await apiClient.post(
        `${enrollmentBaseUrl}/${enrollmentId}/promote`,
        newEnrollmentData
      );
      return res.data?.data ?? res.data;
    },
    [enrollmentBaseUrl]
  );

  return {
    schoolId,
    getStudents,
    getStudentById,
    addStudent,
    updateStudent,
    softDeleteStudent,
    restoreStudent,
    hardDeleteStudent,
    enrollStudent,
    updateStudentRollNumber,
    promoteStudentEnrollment,
  };
}
