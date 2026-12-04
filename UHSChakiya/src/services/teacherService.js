import apiClient from '../api/apiClient';
import { DEFAULT_SCHOOL_ID } from '../constants/config';

const sanitizePayload = (payload) => {
  const cleaned = {};
  Object.keys(payload).forEach((key) => {
    const val = payload[key];
    if (typeof val === 'string') {
      const trimmed = val.trim();
      cleaned[key] = trimmed === '' ? null : trimmed;
    } else if (val !== undefined) {
      cleaned[key] = val;
    }
  });
  return cleaned;
};

export const addTeacher = async (teacherData, schoolId = DEFAULT_SCHOOL_ID) => {
  const effectiveSchoolId = schoolId || DEFAULT_SCHOOL_ID;
  const res = await apiClient.post(`/user/create-teacher/${effectiveSchoolId}`, {
    username: teacherData.username?.trim(),
    name: teacherData.teacherName?.trim() || teacherData.name?.trim(),
    emailId: teacherData.emailId?.trim(),
    mobileNumber: teacherData.mobileNumber?.trim(),
    password: teacherData.password,
    enabled: teacherData.active !== undefined ? Boolean(teacherData.active) : true,
  });
  return res.data?.data ?? res.data;
};

export const getTeachersBySchool = async (schoolId = DEFAULT_SCHOOL_ID) => {
  const effectiveSchoolId = schoolId || DEFAULT_SCHOOL_ID;
  const res = await apiClient.get(`/user/teachers/school/${effectiveSchoolId}`);
  return res.data?.data ?? [];
};

export const getTeacherById = async (teacherId) => {
  const res = await apiClient.get(`/user/teachers/${teacherId}`);
  return res.data?.data ?? null;
};

export const updateTeacherStatus = async (userId, enabled) => {
  const res = await apiClient.patch(`/user/${userId}/status`, null, {
    params: { enabled },
  });
  return res.data?.data ?? null;
};

export const resetTeacherPassword = async (userId, newPassword) => {
  const res = await apiClient.patch(`/user/${userId}/reset-password`, {
    newPassword,
  });
  return res.data;
};

export const getTeacherProfileByUserId = async (userId) => {
  try {
    const res = await apiClient.get(`/user-profiles/user/${userId}`);
    return res.data?.data ?? null;
  } catch (error) {
    if (error.response?.status === 404) {
      return null;
    }
    throw error;
  }
};

export const getTeacherProfileByUsername = async (username) => {
  try {
    const res = await apiClient.get(
      `/user-profiles/username/${encodeURIComponent(username.trim())}`
    );
    return res.data?.data ?? null;
  } catch (error) {
    if (error.response?.status === 404) {
      return null;
    }
    throw error;
  }
};

export const getTeacherProfileByQuery = async (query) => {
  const trimmed = String(query || '').trim();
  if (!trimmed) return null;
  if (/^\d+$/.test(trimmed)) {
    return getTeacherProfileByUserId(Number(trimmed));
  }
  return getTeacherProfileByUsername(trimmed);
};

// Backwards-compatible alias
export const getTeacherByUserId = getTeacherProfileByQuery;

export const upsertTeacherProfile = async (userId, profileData) => {
  const res = await apiClient.put(
    `/user-profiles/user/${userId}`,
    sanitizePayload(profileData)
  );
  return res.data?.data ?? null;
};

export const updateTeacher = upsertTeacherProfile;

export const deleteTeacher = async (userId) => {
  const res = await apiClient.delete(`/user/${userId}`);
  return res.data;
};
