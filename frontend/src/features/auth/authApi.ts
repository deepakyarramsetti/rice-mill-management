import { http } from '../../api/http';
import type { AuthUser } from './authStore';
import { useAuthStore } from './authStore';

export interface AuthResponse {
  accessToken: string;
  expiresInSeconds: number;
  displayName: string;
  permissions: string[];
  passwordChangeRequired: boolean;
}

interface ApiResponse<T> {
  success: boolean;
  data: T;
}

export async function login(username: string, password: string): Promise<AuthResponse> {
  const { data } = await http.post<ApiResponse<AuthResponse>>('/auth/login', { username, password });
  return data.data;
}

export async function loadCurrentUser(): Promise<AuthUser> {
  const { data } = await http.get<ApiResponse<AuthUser>>('/auth/me');
  return data.data;
}

export async function logout(): Promise<void> {
  await http.post('/auth/logout');
}

export async function changePassword(currentPassword: string, newPassword: string): Promise<AuthResponse> {
  const { data } = await http.post<ApiResponse<AuthResponse>>('/auth/change-password', { currentPassword, newPassword });
  return data.data;
}

let bootstrapRefresh: Promise<string> | null = null;

export function refreshAccessToken(): Promise<string> {
  bootstrapRefresh ??= http.post<ApiResponse<AuthResponse>>('/auth/refresh')
    .then(({ data }) => {
      useAuthStore.getState().setSession(data.data.accessToken, {
        username: '',
        displayName: data.data.displayName,
        permissions: data.data.permissions,
        passwordChangeRequired: data.data.passwordChangeRequired,
      });
      return data.data.accessToken;
    })
    .finally(() => { bootstrapRefresh = null; });
  return bootstrapRefresh;
}
