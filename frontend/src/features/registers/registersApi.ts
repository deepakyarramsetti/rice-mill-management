import { http } from '../../api/http';

export type RegisterType = 'purchases' | 'sales' | 'inward' | 'outward' | 'stock';

export interface RegisterFilters {
  fromDate: string;
  toDate: string;
  partyId: string;
  productId: string;
  warehouseId: string;
  page: number;
  size: number;
}

export interface RegisterRow {
  date: string | null;
  documentNumber: string | null;
  partyName: string | null;
  productName: string | null;
  warehouseName: string | null;
  quantity: number | null;
  unit: string | null;
  amount: number | null;
  status: string | null;
  invoiceStatus: string | null;
  openingQuantity: number | null;
  inwardQuantity: number | null;
  outwardQuantity: number | null;
  closingQuantity: number | null;
}

export interface RegisterTotals {
  records: number;
  quantity: number;
  amount: number;
  openingQuantity: number;
  inwardQuantity: number;
  outwardQuantity: number;
  closingQuantity: number;
}

export interface RegisterPage {
  type: string;
  items: RegisterRow[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  totals: RegisterTotals;
}

export interface RegisterOption {
  id: number;
  code: string;
  name: string;
}

export interface RegisterOptions {
  parties: RegisterOption[];
  products: RegisterOption[];
  warehouses: RegisterOption[];
}

interface ApiResponse<T> {
  data: T;
}

function queryParams(filters: RegisterFilters, includePage = true) {
  return {
    fromDate: filters.fromDate || undefined,
    toDate: filters.toDate || undefined,
    partyId: filters.partyId || undefined,
    productId: filters.productId || undefined,
    warehouseId: filters.warehouseId || undefined,
    ...(includePage ? { page: filters.page, size: filters.size } : {}),
  };
}

export async function loadRegister(type: RegisterType, filters: RegisterFilters): Promise<RegisterPage> {
  const { data } = await http.get<ApiResponse<RegisterPage>>(`/registers/${type}`, { params: queryParams(filters) });
  return data.data;
}

export async function loadRegisterOptions(type: RegisterType): Promise<RegisterOptions> {
  const { data } = await http.get<ApiResponse<RegisterOptions>>(`/registers/${type}/options`);
  return data.data;
}

export async function loadAllRegisterRows(
  type: RegisterType,
  filters: RegisterFilters,
): Promise<{ items: RegisterRow[]; totals: RegisterTotals }> {
  const firstPage = await loadRegister(type, { ...filters, page: 0, size: 200 });
  const items = [...firstPage.items];
  for (let page = 1; page < firstPage.totalPages; page++) {
    const result = await loadRegister(type, { ...filters, page, size: 200 });
    items.push(...result.items);
  }
  return { items, totals: firstPage.totals };
}

export async function downloadRegisterXlsx(type: RegisterType, filters: RegisterFilters): Promise<Blob> {
  const { data } = await http.get<Blob>(`/registers/${type}/export.xlsx`, {
    params: queryParams(filters, false),
    responseType: 'blob',
  });
  return data;
}
