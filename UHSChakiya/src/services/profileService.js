import apiClient from '../api/apiClient';

export const getMyProfile = async () => {
  const res = await apiClient.get('/user-profiles/me');
  return res.data?.data ?? null;
};

export const updateMyAvatar = async (imageUrl) => {
  const res = await apiClient.patch('/user-profiles/me/avatar', { imageUrl });
  return res.data?.data ?? null;
};
