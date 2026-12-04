import apiClient from '../api/apiClient';
import { DEFAULT_SCHOOL_ID } from '../constants/config';

export const getPublicFaculty = async (schoolId = DEFAULT_SCHOOL_ID) => {
  const effectiveSchoolId = schoolId || DEFAULT_SCHOOL_ID;
  const response = await apiClient.get(`/schools/${effectiveSchoolId}/faculty`);
  return response.data?.data ?? [];
};

export const getInitials = (name) => {
  const parts = String(name || '')
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (parts.length === 0) return 'F';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
};

export const formatFacultySubtitle = (faculty) => {
  if (!faculty) return 'Faculty';
  const subject = faculty.appointedSubject?.trim();
  const exp =
    typeof faculty.experienceYears === 'number' && faculty.experienceYears >= 0
      ? `${faculty.experienceYears} ${faculty.experienceYears === 1 ? 'Year' : 'Years'}`
      : null;
  const category = faculty.classCategory?.trim();
  const secondary = exp || category;

  if (subject && secondary) {
    return `${subject} | ${secondary}`;
  }
  return subject || secondary || 'Faculty';
};
