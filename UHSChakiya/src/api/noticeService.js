import apiClient from './apiClient';
import { DEFAULT_SCHOOL_ID } from '../constants/config';

const buildNoticeBasePath = (schoolId = DEFAULT_SCHOOL_ID) =>
  `/schools/${schoolId || DEFAULT_SCHOOL_ID}/notices`;

// Get active notices for public/home/student view
export const getActiveNotices = async (schoolId = DEFAULT_SCHOOL_ID) => {
  try {
    const res = await apiClient.get(`${buildNoticeBasePath(schoolId)}/active`);
    return res.data?.data ?? [];
  } catch (error) {
    console.error('Error fetching active notices:', error);
    throw error;
  }
};

// Get all notices (active + expired) for admin/teacher management
export const getAllNotices = async (schoolId = DEFAULT_SCHOOL_ID) => {
  try {
    const res = await apiClient.get(buildNoticeBasePath(schoolId));
    return res.data?.data ?? [];
  } catch (error) {
    console.error('Error fetching all notices:', error);
    throw error;
  }
};

// Backwards-compatible alias for active notices
export const getNotices = getActiveNotices;

// Get a specific notice by ID
export const getNoticeById = async (schoolId = DEFAULT_SCHOOL_ID, noticeId) => {
  try {
    const res = await apiClient.get(`${buildNoticeBasePath(schoolId)}/${noticeId}`);
    return res.data?.data ?? null;
  } catch (error) {
    console.error('Error fetching notice:', error);
    throw error;
  }
};

// Create a new notice
export const createNotice = async (schoolId = DEFAULT_SCHOOL_ID, noticeData) => {
  try {
    const effectiveSchoolId = schoolId || DEFAULT_SCHOOL_ID;
    const res = await apiClient.post(buildNoticeBasePath(effectiveSchoolId), {
      ...noticeData,
      schoolId: effectiveSchoolId,
    });
    return res.data?.data ?? null;
  } catch (error) {
    console.error('Error creating notice:', error);
    throw error;
  }
};

// Update an existing notice
export const updateNotice = async (schoolId = DEFAULT_SCHOOL_ID, noticeId, noticeData) => {
  try {
    const effectiveSchoolId = schoolId || DEFAULT_SCHOOL_ID;
    const res = await apiClient.put(
      `${buildNoticeBasePath(effectiveSchoolId)}/${noticeId}`,
      {
        ...noticeData,
        schoolId: effectiveSchoolId,
      }
    );
    return res.data?.data ?? null;
  } catch (error) {
    console.error('Error updating notice:', error);
    throw error;
  }
};

// Delete a notice
export const deleteNotice = async (schoolId = DEFAULT_SCHOOL_ID, noticeId) => {
  try {
    const res = await apiClient.delete(`${buildNoticeBasePath(schoolId)}/${noticeId}`);
    return res.data;
  } catch (error) {
    console.error('Error deleting notice:', error);
    throw error;
  }
};
