jest.mock('../src/api/apiClient', () => ({
  get: jest.fn(),
  post: jest.fn(),
  put: jest.fn(),
  delete: jest.fn(),
}));

import apiClient from '../src/api/apiClient';
import {
  getActiveNotices,
  getAllNotices,
  getNoticeById,
  createNotice,
  updateNotice,
  deleteNotice,
} from '../src/api/noticeService';

describe('noticeService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('fetches active notices with default schoolId 2 and unwraps data', async () => {
    const notices = [{ id: 1, title: 'Exam Notice' }];
    apiClient.get.mockResolvedValue({ data: { success: true, data: notices } });

    const result = await getActiveNotices();

    expect(apiClient.get).toHaveBeenCalledWith('/schools/2/notices/active');
    expect(result).toEqual(notices);
  });

  it('fetches all notices for a given schoolId', async () => {
    const notices = [{ id: 2, title: 'All Notice' }];
    apiClient.get.mockResolvedValue({ data: { success: true, data: notices } });

    const result = await getAllNotices(5);

    expect(apiClient.get).toHaveBeenCalledWith('/schools/5/notices');
    expect(result).toEqual(notices);
  });

  it('fetches notice by id', async () => {
    const notice = { id: 9, title: 'Single' };
    apiClient.get.mockResolvedValue({ data: { success: true, data: notice } });

    const result = await getNoticeById(2, 9);

    expect(apiClient.get).toHaveBeenCalledWith('/schools/2/notices/9');
    expect(result).toEqual(notice);
  });

  it('creates a notice including schoolId in path and body', async () => {
    const created = { id: 10, schoolId: 2, title: 'Holiday' };
    apiClient.post.mockResolvedValue({ data: { success: true, data: created } });

    const result = await createNotice(2, {
      title: 'Holiday',
      description: 'School closed',
    });

    expect(apiClient.post).toHaveBeenCalledWith('/schools/2/notices', {
      title: 'Holiday',
      description: 'School closed',
      schoolId: 2,
    });
    expect(result).toEqual(created);
  });

  it('updates a notice including schoolId in path and body', async () => {
    const updated = { id: 10, schoolId: 2, title: 'Updated' };
    apiClient.put.mockResolvedValue({ data: { success: true, data: updated } });

    const result = await updateNotice(2, 10, {
      title: 'Updated',
      description: 'Updated details',
    });

    expect(apiClient.put).toHaveBeenCalledWith('/schools/2/notices/10', {
      title: 'Updated',
      description: 'Updated details',
      schoolId: 2,
    });
    expect(result).toEqual(updated);
  });

  it('deletes a notice by schoolId and noticeId', async () => {
    apiClient.delete.mockResolvedValue({ data: { success: true } });

    const result = await deleteNotice(2, 10);

    expect(apiClient.delete).toHaveBeenCalledWith('/schools/2/notices/10');
    expect(result).toEqual({ success: true });
  });
});
