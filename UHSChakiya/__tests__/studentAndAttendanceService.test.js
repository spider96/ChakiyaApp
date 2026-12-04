jest.mock(
  '@react-native-async-storage/async-storage',
  () => require('@react-native-async-storage/async-storage/jest/async-storage-mock')
);

jest.mock('../src/navigation/navigationService', () => ({
  goHome: jest.fn(),
}));

jest.mock('../src/api/apiClient', () => ({
  get: jest.fn(),
  post: jest.fn(),
  put: jest.fn(),
  patch: jest.fn(),
  delete: jest.fn(),
}));

import React from 'react';
import ReactTestRenderer, { act } from 'react-test-renderer';
import apiClient from '../src/api/apiClient';
import { AuthContext } from '../src/auth/AuthContext';
import useSchoolStudents from '../src/services/studentService';
import {
  getClasses,
  getClassAttendanceSheet,
  markBulkAttendance,
  getClassAttendance,
  getStudentAttendance,
  getStudentAttendanceSummary,
  getClassWiseStats,
  getMonthWiseStats,
  getStudentWiseStats,
} from '../src/services/attendanceService';

describe('attendanceService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('loads active classes and attendance sheet for a class/date', async () => {
    const classes = [{ id: 10, className: 'Class 5', section: 'A' }];
    const sheet = [{ studentClassId: 1, studentId: 55, studentName: 'Aarav', marked: false }];

    apiClient.get
      .mockResolvedValueOnce({ data: { success: true, data: classes } })
      .mockResolvedValueOnce({ data: { success: true, data: sheet } });

    const classRes = await getClasses(2);
    const sheetRes = await getClassAttendanceSheet(2, 10, '2026-04-15');

    expect(apiClient.get).toHaveBeenNthCalledWith(1, '/schools/2/classes/active');
    expect(apiClient.get).toHaveBeenNthCalledWith(2, '/schools/2/attendance/class/10/sheet', {
      params: { date: '2026-04-15' },
    });
    expect(classRes).toEqual(classes);
    expect(sheetRes).toEqual(sheet);
  });

  it('submits bulk attendance upsert and fetches stats endpoints', async () => {
    apiClient.post.mockResolvedValue({
      data: { success: true, data: { totalProcessed: 2, createdCount: 2, updatedCount: 0 } },
    });
    apiClient.get
      .mockResolvedValueOnce({ data: { success: true, data: [{ id: 1 }] } })
      .mockResolvedValueOnce({ data: { success: true, data: [{ id: 2 }] } })
      .mockResolvedValueOnce({ data: { success: true, data: { attendancePercentage: 90 } } })
      .mockResolvedValueOnce({ data: { success: true, data: [{ schoolClassId: 10 }] } })
      .mockResolvedValueOnce({ data: { success: true, data: { monthlyBreakdowns: [{ month: 4 }] } } })
      .mockResolvedValueOnce({ data: { success: true, data: [{ studentId: 55 }] } });

    const bulkRes = await markBulkAttendance(2, 10, '2026-04-15', [
      { studentClassId: 1, status: 'PRESENT' },
    ]);
    expect(apiClient.post).toHaveBeenCalledWith(
      '/schools/2/attendance/class/10/bulk',
      [{ studentClassId: 1, status: 'PRESENT' }],
      { params: { date: '2026-04-15' } }
    );
    expect(bulkRes.totalProcessed).toBe(2);

    await getClassAttendance(2, 10, '2026-04-15');
    await getStudentAttendance(2, 55, '2026-04-01', '2026-04-30');
    await getStudentAttendanceSummary(2, 55, '2026-04-01', '2026-04-30');
    await getClassWiseStats(2, 4, 2026);
    const months = await getMonthWiseStats(2, 10, 2026);
    const studentStats = await getStudentWiseStats(2, 10, 4, 2026);

    expect(months).toEqual([{ month: 4 }]);
    expect(studentStats).toEqual([{ studentId: 55 }]);
  });
});

describe('useSchoolStudents hook', () => {
  let hookApi;

  function HookHarness() {
    hookApi = useSchoolStudents();
    return null;
  }

  beforeEach(() => {
    jest.clearAllMocks();
    act(() => {
      ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: { schoolId: 2, role: 'ROLE_ADMIN' } }}>
          <HookHarness />
        </AuthContext.Provider>
      );
    });
  });

  it('fetches students by status and executes soft delete, restore, and hard delete', async () => {
    apiClient.get.mockResolvedValue({ data: { success: true, data: [{ id: 55 }] } });
    apiClient.delete.mockResolvedValue({ data: { success: true } });
    apiClient.patch.mockResolvedValue({ data: { success: true, data: { id: 55, active: true } } });

    const list = await hookApi.getStudents('INACTIVE');
    expect(apiClient.get).toHaveBeenCalledWith('/students/2', { params: { status: 'INACTIVE' } });
    expect(list).toEqual([{ id: 55 }]);

    await hookApi.softDeleteStudent(55);
    expect(apiClient.delete).toHaveBeenCalledWith('/students/2/55');

    const restored = await hookApi.restoreStudent(55);
    expect(apiClient.patch).toHaveBeenCalledWith('/students/2/55/restore');
    expect(restored.active).toBe(true);

    await hookApi.hardDeleteStudent(55);
    expect(apiClient.delete).toHaveBeenCalledWith('/students/2/55/permanent');
  });

  it('updates roll number and promotes enrollment', async () => {
    apiClient.patch.mockResolvedValue({ data: { success: true, data: { rollNumber: '12' } } });
    apiClient.post.mockResolvedValue({ data: { success: true, data: { id: 100 } } });

    await hookApi.updateStudentRollNumber(99, ' 12 ');
    expect(apiClient.patch).toHaveBeenCalledWith(
      '/v1/schools/2/enrollments/99/roll-number',
      '12',
      { headers: { 'Content-Type': 'text/plain' } }
    );

    await hookApi.promoteStudentEnrollment(99, {
      studentId: 55,
      schoolClassId: 11,
      rollNumber: '1',
    });
    expect(apiClient.post).toHaveBeenCalledWith(
      '/v1/schools/2/enrollments/99/promote',
      { studentId: 55, schoolClassId: 11, rollNumber: '1' }
    );
  });
});
