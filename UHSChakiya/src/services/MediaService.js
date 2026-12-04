import apiClient from '../api/apiClient';

export async function uploadImage(image) {
  const formData = new FormData();

  formData.append('file', {
    uri: image.uri,
    type: image.type || 'image/jpeg',
    name: image.fileName || image.name || `image_${Date.now()}.jpg`,
  });

  const response = await apiClient.post(
    '/upload/image',
    formData,
    {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
      transformRequest: () => formData,
    }
  );

  return response.data;
}

export async function getImage(imageUrl) {
  if (!imageUrl) return null;
  if (imageUrl.startsWith('http://') || imageUrl.startsWith('https://')) {
    return imageUrl;
  }
  const response = await apiClient.get(
    `/upload/signed-url/${encodeURIComponent(imageUrl)}`
  );
  return response.data?.url ?? null;
}
