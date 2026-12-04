import axios from 'axios';
import { globalLogout } from '../auth/AuthContext';
import { getUser } from '../utils/storage';

const apiClient = axios.create({
  //baseURL: 'http://10.0.2.2:8080/api', // change if needed
  //baseURL: 'http://192.168.219.127:8080/api', // change if needed
  // baseURL: 'http://10.54.165.127:8080/api', // change if needed
  //  baseURL: 'http://192.168.31.228:8080/api', // change if needed
  baseURL: 'http://192.168.31.227:8080/api', // change if needed
  // baseURL: 'http://192.168.1.2:8080/api', // change if needed
  headers: {
    'Content-Type': 'application/json',
  },
});


// REQUEST INTERCEPTOR: Adds token to every call
apiClient.interceptors.request.use(
  async (config) => {
    const user = await getUser();
    // Assuming your user object has a 'token' property
    if (user && user.token) {
      config.headers.Authorization = `Bearer ${user.token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);


apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const status = error.response?.status;
    const requestUrl = error.config?.url || '';
    const isAuthRequest = requestUrl.includes('/auth/login');

    // Only force-logout on 401 for authenticated requests (not login attempts or 403 permission denials)
    if (status === 401 && !isAuthRequest) {
      const user = await getUser();
      if (user?.token) {
        await globalLogout('EXPIRED');
      }
    }
    return Promise.reject(error);
  }
);

export default apiClient;