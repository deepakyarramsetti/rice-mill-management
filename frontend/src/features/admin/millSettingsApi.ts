import { http } from '../../api/http';

interface ApiResponse<T> {
  data: T;
}

export interface MillSettings {
  id: number;
  name: string;
  address: string | null;
  gstin: string | null;
  stateCode: string | null;
  phone: string | null;
  bankName: string | null;
  bankAccountNumber: string | null;
  bankIfsc: string | null;
  logoDataUrl: string | null;
}

export interface MillSettingsRequest {
  name: string;
  address: string | null;
  gstin: string | null;
  stateCode: string | null;
  phone: string | null;
  bankName: string | null;
  bankAccountNumber: string | null;
  bankIfsc: string | null;
}

export interface MillPrintDetails {
  name: string;
  address: string | null;
  gstin: string | null;
  stateCode: string | null;
  phone: string | null;
  bankName: string | null;
  bankAccountNumber: string | null;
  bankIfsc: string | null;
  logoDataUrl: string | null;
}

export async function fetchMillSettings(): Promise<MillSettings> {
  const { data } = await http.get<ApiResponse<MillSettings>>('/admin/mill-settings');
  return data.data;
}

export async function fetchMillPrintDetails(): Promise<MillPrintDetails> {
  const { data } = await http.get<ApiResponse<MillPrintDetails>>('/mill-settings/print-details');
  return data.data;
}

export async function updateMillSettings(settings: MillSettingsRequest, logo: File | null): Promise<MillSettings> {
  const body = new FormData();
  body.append('settings', new Blob([JSON.stringify(settings)], { type: 'application/json' }));
  if (logo) body.append('logo', logo);
  const { data } = await http.put<ApiResponse<MillSettings>>('/admin/mill-settings', body, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data.data;
}
