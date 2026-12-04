jest.mock('../src/api/apiClient', () => ({
  get: jest.fn(),
  post: jest.fn(),
  put: jest.fn(),
  delete: jest.fn(),
}));

jest.mock('../src/services/MediaService', () => ({
  uploadImage: jest.fn(),
}));

import apiClient from '../src/api/apiClient';
import { uploadImage } from '../src/services/MediaService';
import {
  getSchoolGallery,
  getSchoolBanners,
  uploadGalleryImage,
  updateSchoolBanners,
  deleteGalleryImage,
} from '../src/services/galleryService';

describe('galleryService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('fetches gallery images and active banners for default/custom schoolId', async () => {
    apiClient.get
      .mockResolvedValueOnce({ data: { data: [{ id: 1, fileName: 'a.jpg' }] } })
      .mockResolvedValueOnce({ data: { data: [{ id: 1, banner: true, bannerOrder: 1 }] } });

    const gallery = await getSchoolGallery();
    const banners = await getSchoolBanners(5);

    expect(apiClient.get).toHaveBeenNthCalledWith(1, '/schools/2/gallery');
    expect(apiClient.get).toHaveBeenNthCalledWith(2, '/schools/5/gallery/banners');
    expect(gallery).toHaveLength(1);
    expect(banners).toHaveLength(1);
  });

  it('uploads file first then registers gallery metadata', async () => {
    uploadImage.mockResolvedValue({ success: true, imageUrl: 'uploaded-123.jpg' });
    apiClient.post.mockResolvedValue({
      data: { data: { id: 9, fileName: 'uploaded-123.jpg', title: 'Sports Day' } },
    });

    const result = await uploadGalleryImage(2, { uri: 'file://test.jpg' }, '  Sports Day  ');

    expect(uploadImage).toHaveBeenCalledWith({ uri: 'file://test.jpg' });
    expect(apiClient.post).toHaveBeenCalledWith('/schools/2/gallery', {
      fileName: 'uploaded-123.jpg',
      title: 'Sports Day',
    });
    expect(result.id).toBe(9);
  });

  it('updates selected banners and deletes gallery image', async () => {
    apiClient.put.mockResolvedValue({ data: { data: [{ id: 3 }, { id: 1 }] } });
    apiClient.delete.mockResolvedValue({ data: { success: true } });

    const updated = await updateSchoolBanners(2, [3, 1]);
    await deleteGalleryImage(2, 3);

    expect(apiClient.put).toHaveBeenCalledWith('/schools/2/gallery/banners', {
      imageIds: [3, 1],
    });
    expect(apiClient.delete).toHaveBeenCalledWith('/schools/2/gallery/3');
    expect(updated).toHaveLength(2);
  });
});
