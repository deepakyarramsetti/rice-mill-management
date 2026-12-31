import { http } from '../../api/http';

interface ApiResponse<T> {
  data: T;
}

export interface AdminUser {
  id: number;
  username: string;
  displayName: string;
  active: boolean;
  passwordChangeRequired: boolean;
  roleCodes: string[];
}

export interface RoleOption {
  id: number;
  code: string;
  name: string;
}

export interface ResetPasswordResult {
  id: number;
  username: string;
  temporaryPassword: string;
  passwordChangeRequired: boolean;
}

export async function fetchAdminUsers(): Promise<AdminUser[]> {
  const { data } = await http.get<ApiResponse<AdminUser[]>>('/admin/users');
  return data.data;
}

export async function fetchRoles(): Promise<RoleOption[]> {
  const { data } = await http.get<ApiResponse<RoleOption[]>>('/admin/roles');
  return data.data;
}

export async function createAdminUser(input: {
  username: string;
  displayName: string;
  password: string;
  roleCodes: string[];
}): Promise<AdminUser> {
  const { data } = await http.post<ApiResponse<AdminUser>>('/admin/users', input);
  return data.data;
}

export async function updateAdminUser(id: number, input: {
  username: string;
  displayName: string;
  active: boolean;
  roleCodes: string[];
}): Promise<AdminUser> {
  const { data } = await http.put<ApiResponse<AdminUser>>(`/admin/users/${id}`, input);
  return data.data;
}

export async function deactivateAdminUser(id: number): Promise<AdminUser> {
  const { data } = await http.patch<ApiResponse<AdminUser>>(`/admin/users/${id}/deactivate`);
  return data.data;
}

export async function resetAdminUserPassword(id: number): Promise<ResetPasswordResult> {
  const { data } = await http.post<ApiResponse<ResetPasswordResult>>(`/admin/users/${id}/reset-password`);
  return data.data;
}
