import apiClient from '../api/apiClient';
import { DEFAULT_SCHOOL_ID } from '../constants/config';

const sid = (schoolId) => schoolId || DEFAULT_SCHOOL_ID;

export const getClasses = async (schoolId = DEFAULT_SCHOOL_ID) => {
  const res = await apiClient.get(`/schools/${sid(schoolId)}/classes/active`);
  return res.data?.data ?? [];
};

export const getStudentsBySchool = async (schoolId = DEFAULT_SCHOOL_ID) => {
  const res = await apiClient.get(`/students/${sid(schoolId)}`, {
    params: { status: 'ACTIVE' },
  });
  return res.data?.data ?? [];
};

export const getClassAttendanceSheet = async (
  schoolId = DEFAULT_SCHOOL_ID,
  classId,
  date
) => {
  const res = await apiClient.get(
    `/schools/${sid(schoolId)}/attendance/class/${classId}/sheet`,
    { params: { date } }
  );
  return res.data?.data ?? [];
};

export const markBulkAttendance = async (
  schoolId = DEFAULT_SCHOOL_ID,
  classId,
  date,
  entries
) => {
  const res = await apiClient.post(
    `/schools/${sid(schoolId)}/attendance/class/${classId}/bulk`,
    entries,
    { params: { date } }
  );
  return res.data?.data ?? res.data;
};

export const updateAttendanceRecord = async (
  schoolId = DEFAULT_SCHOOL_ID,
  attendanceId,
  payload
) => {
  const res = await apiClient.put(
    `/schools/${sid(schoolId)}/attendance/${attendanceId}`,
    payload
  );
  return res.data?.data ?? null;
};

export const deleteAttendanceRecord = async (
  schoolId = DEFAULT_SCHOOL_ID,
  attendanceId
) => {
  const res = await apiClient.delete(
    `/schools/${sid(schoolId)}/attendance/${attendanceId}`
  );
  return res.data;
};

export const getClassAttendance = async (
  schoolId = DEFAULT_SCHOOL_ID,
  classId,
  date
) => {
  const res = await apiClient.get(
    `/schools/${sid(schoolId)}/attendance/class/${classId}`,
    { params: { date } }
  );
  return res.data?.data ?? [];
};

export const getStudentAttendance = async (
  schoolId = DEFAULT_SCHOOL_ID,
  studentId,
  startDate,
  endDate
) => {
  const params = startDate && endDate ? { startDate, endDate } : {};
  const res = await apiClient.get(
    `/schools/${sid(schoolId)}/attendance/student/${studentId}`,
    { params }
  );
  return res.data?.data ?? [];
};

export const getStudentAttendanceSummary = async (
  schoolId = DEFAULT_SCHOOL_ID,
  studentId,
  startDate,
  endDate
) => {
  const res = await apiClient.get(
    `/schools/${sid(schoolId)}/attendance/student/${studentId}/summary`,
    { params: { startDate, endDate } }
  );
  return res.data?.data ?? null;
};

export const getClassWiseStats = async (
  schoolId = DEFAULT_SCHOOL_ID,
  month,
  year
) => {
  const res = await apiClient.get(
    `/schools/${sid(schoolId)}/attendance/stats/classes`,
    { params: { month, year } }
  );
  return res.data?.data ?? [];
};

export const getMonthWiseStats = async (
  schoolId = DEFAULT_SCHOOL_ID,
  classId,
  year
) => {
  const res = await apiClient.get(
    `/schools/${sid(schoolId)}/attendance/class/${classId}/monthly`,
    { params: { year } }
  );
  return res.data?.data?.monthlyBreakdowns ?? [];
};

export const getStudentWiseStats = async (
  schoolId = DEFAULT_SCHOOL_ID,
  classId,
  month,
  year
) => {
  const res = await apiClient.get(
    `/schools/${sid(schoolId)}/attendance/class/${classId}/students/monthly`,
    { params: { month, year } }
  );
  return res.data?.data ?? [];
};
