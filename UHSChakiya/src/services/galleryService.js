import apiClient from '../api/apiClient';
import { DEFAULT_SCHOOL_ID } from '../constants/config';
import { uploadImage } from './MediaService';

const buildGalleryBasePath = (schoolId = DEFAULT_SCHOOL_ID) =>
  `/schools/${schoolId || DEFAULT_SCHOOL_ID}/gallery`;

export const getSchoolGallery = async (schoolId = DEFAULT_SCHOOL_ID) => {
  const res = await apiClient.get(buildGalleryBasePath(schoolId));
  return res.data?.data ?? [];
};

export const getSchoolBanners = async (schoolId = DEFAULT_SCHOOL_ID) => {
  const res = await apiClient.get(`${buildGalleryBasePath(schoolId)}/banners`);
  return res.data?.data ?? [];
};

export const addGalleryImage = async (
  schoolId = DEFAULT_SCHOOL_ID,
  { fileName, title }
) => {
  const res = await apiClient.post(buildGalleryBasePath(schoolId), {
    fileName,
    title: title?.trim() || null,
  });
  return res.data?.data ?? null;
};

export const uploadGalleryImage = async (
  schoolId = DEFAULT_SCHOOL_ID,
  imageAsset,
  title = ''
) => {
  const uploadRes = await uploadImage(imageAsset);
  if (!uploadRes?.imageUrl) {
    throw new Error(uploadRes?.message || 'Image upload failed');
  }
  return addGalleryImage(schoolId, {
    fileName: uploadRes.imageUrl,
    title,
  });
};

export const updateSchoolBanners = async (
  schoolId = DEFAULT_SCHOOL_ID,
  imageIds = []
) => {
  const res = await apiClient.put(`${buildGalleryBasePath(schoolId)}/banners`, {
    imageIds,
  });
  return res.data?.data ?? [];
};

export const deleteGalleryImage = async (
  schoolId = DEFAULT_SCHOOL_ID,
  imageId
) => {
  const res = await apiClient.delete(
    `${buildGalleryBasePath(schoolId)}/${imageId}`
  );
  return res.data;
};
