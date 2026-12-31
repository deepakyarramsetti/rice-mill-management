import axios from 'axios';
import type { AxiosError, InternalAxiosRequestConfig } from 'axios';
import { useAuthStore } from '../features/auth/authStore';

const baseURL = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? 'http://localhost:8080/api';

export const http = axios.create({
  baseURL,
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
});

let refreshRequest: Promise<string> | null = null;

interface ApiResponse<T> {
  data: T;
}

interface RetriableRequest extends InternalAxiosRequestConfig {
  _retried?: boolean;
}

http.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = useAuthStore.getState().accessToken;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

http.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as RetriableRequest | undefined;
    if (error.response?.status !== 401 || !original || original._retried || original.url?.includes('/auth/')) {
      return Promise.reject(error);
    }

    original._retried = true;
    refreshRequest ??= axios.post<ApiResponse<{ accessToken: string }>>(
      `${baseURL}/auth/refresh`,
      {},
      { withCredentials: true },
    )
      .then(({ data }) => {
        useAuthStore.getState().setAccessToken(data.data.accessToken);
        return data.data.accessToken;
      })
      .catch((refreshError: unknown) => {
        useAuthStore.getState().clear();
        window.location.assign('/login');
        return Promise.reject(refreshError);
      })
      .finally(() => {
        refreshRequest = null;
      });

    const token = await refreshRequest;
    original.headers.Authorization = `Bearer ${token}`;
    return http(original);
  },
);
