import { useCallback, useContext } from 'react';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import apiClient from '../api/apiClient';

export default function useSchoolClasses() {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);
  const baseUrl = `/schools/${schoolId}/classes`;

  const getSchoolClasses = useCallback(async () => {
    const res = await apiClient.get(`${baseUrl}/active`);
    return res.data?.data ?? [];
  }, [baseUrl]);

  const getAllSchoolClasses = useCallback(
    async (page = 0, size = 100) => {
      const res = await apiClient.get(baseUrl, {
        params: { page, size, sort: 'academicYear,desc' },
      });
      const pageData = res.data?.data;
      return Array.isArray(pageData?.content) ? pageData.content : (pageData || []);
    },
    [baseUrl]
  );

  const addSchoolClass = useCallback(
    async (classData) => {
      const res = await apiClient.post(baseUrl, {
        ...classData,
        schoolId,
      });
      return res.data?.data ?? res.data;
    },
    [baseUrl, schoolId]
  );

  const updateSchoolClass = useCallback(
    async (classId, classData) => {
      const res = await apiClient.put(`${baseUrl}/${classId}`, {
        ...classData,
        schoolId,
      });
      return res.data?.data ?? res.data;
    },
    [baseUrl, schoolId]
  );

  const deactivateSchoolClass = useCallback(
    async (classId) => {
      const res = await apiClient.patch(`${baseUrl}/${classId}/deactivate`);
      return res.data;
    },
    [baseUrl]
  );

  const activateSchoolClass = useCallback(
    async (classId) => {
      const res = await apiClient.patch(`${baseUrl}/${classId}/activate`);
      return res.data;
    },
    [baseUrl]
  );

  const deleteSchoolClass = useCallback(
    async (classId) => {
      const res = await apiClient.delete(`${baseUrl}/${classId}`);
      return res.data;
    },
    [baseUrl]
  );

  return {
    schoolId,
    getSchoolClasses,
    getAllSchoolClasses,
    addSchoolClass,
    updateSchoolClass,
    deactivateSchoolClass,
    activateSchoolClass,
    deleteSchoolClass,
  };
}
