jest.mock('../src/api/apiClient', () => ({
  get: jest.fn(),
  post: jest.fn(),
  put: jest.fn(),
  patch: jest.fn(),
  delete: jest.fn(),
}));

import apiClient from '../src/api/apiClient';
import {
  addTeacher,
  getTeachersBySchool,
  updateTeacherStatus,
  getTeacherProfileByQuery,
  upsertTeacherProfile,
} from '../src/services/teacherService';
import { getMyProfile, updateMyAvatar } from '../src/services/profileService';

describe('teacherService & profileService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('creates teacher for the given schoolId and returns created user', async () => {
    const created = { id: 21, username: 'shiv', name: 'Shiv Kumar' };
    apiClient.post.mockResolvedValue({ data: { success: true, data: created } });

    const res = await addTeacher(
      {
        username: 'shiv',
        teacherName: 'Shiv Kumar',
        emailId: 'shiv@uhs.edu',
        mobileNumber: '9876543210',
        password: 'password123',
        active: true,
      },
      2
    );

    expect(apiClient.post).toHaveBeenCalledWith('/user/create-teacher/2', {
      username: 'shiv',
      name: 'Shiv Kumar',
      emailId: 'shiv@uhs.edu',
      mobileNumber: '9876543210',
      password: 'password123',
      enabled: true,
    });
    expect(res).toEqual(created);
  });

  it('lists teachers by schoolId', async () => {
    const teachers = [{ id: 21, name: 'Shiv' }];
    apiClient.get.mockResolvedValue({ data: { success: true, data: teachers } });

    const res = await getTeachersBySchool(2);

    expect(apiClient.get).toHaveBeenCalledWith('/user/teachers/school/2');
    expect(res).toEqual(teachers);
  });

  it('toggles teacher status', async () => {
    apiClient.patch.mockResolvedValue({
      data: { success: true, data: { id: 21, enabled: false } },
    });

    const res = await updateTeacherStatus(21, false);

    expect(apiClient.patch).toHaveBeenCalledWith('/user/21/status', null, {
      params: { enabled: false },
    });
    expect(res).toEqual({ id: 21, enabled: false });
  });

  it('resolves teacher profile by numeric ID or username', async () => {
    apiClient.get.mockResolvedValue({
      data: { success: true, data: { userId: 21, username: 'shiv' } },
    });

    await getTeacherProfileByQuery('21');
    expect(apiClient.get).toHaveBeenCalledWith('/user-profiles/user/21');

    await getTeacherProfileByQuery('shiv');
    expect(apiClient.get).toHaveBeenCalledWith('/user-profiles/username/shiv');
  });

  it('sanitizes empty strings to null when upserting full teacher profile', async () => {
    apiClient.put.mockResolvedValue({
      data: { success: true, data: { userId: 21, name: 'Shiv Kumar' } },
    });

    await upsertTeacherProfile(21, {
      name: '  Shiv Kumar  ',
      panNumber: '',
      aadhaarNumber: '',
      appointedSubject: 'Maths',
    });

    expect(apiClient.put).toHaveBeenCalledWith('/user-profiles/user/21', {
      name: 'Shiv Kumar',
      panNumber: null,
      aadhaarNumber: null,
      appointedSubject: 'Maths',
    });
  });

  it('fetches own profile and updates only own avatar', async () => {
    apiClient.get.mockResolvedValue({
      data: { success: true, data: { userId: 21, username: 'shiv' } },
    });
    apiClient.patch.mockResolvedValue({
      data: { success: true, data: { userId: 21, imageUrl: 'pic.jpg' } },
    });

    const profile = await getMyProfile();
    expect(apiClient.get).toHaveBeenCalledWith('/user-profiles/me');
    expect(profile.username).toBe('shiv');

    const updated = await updateMyAvatar('pic.jpg');
    expect(apiClient.patch).toHaveBeenCalledWith('/user-profiles/me/avatar', {
      imageUrl: 'pic.jpg',
    });
    expect(updated.imageUrl).toBe('pic.jpg');
  });
});
