import { http } from '../../api/http';

interface ApiResponse<T> {
  success: boolean;
  data: T;
}

export type InventoryType = 'PADDY' | 'PRODUCT' | 'PACKAGING';

export interface InventoryOption {
  id: number;
  code: string;
  name: string;
}

export interface PaddyOption {
  lotId: number;
  itemId: number;
  itemCode: string;
  itemName: string;
  warehouseId: number;
  warehouseName: string;
  quantityKg: number;
}

export interface InventoryLookups {
  warehouses: InventoryOption[];
  products: InventoryOption[];
  packaging: InventoryOption[];
  paddyLots: PaddyOption[];
}

export interface InventoryStockRow {
  inventoryType: InventoryType;
  itemId: number;
  itemCode: string;
  itemName: string;
  lotId: number | null;
  lotNumber: string | null;
  warehouseId: number;
  warehouseName: string;
  quantity: number;
  unit: string;
  unitCostPerKg: number;
  stockValue: number;
}

export interface InventoryLedgerRow {
  inventoryType: InventoryType;
  itemId: number;
  itemCode: string;
  itemName: string;
  lotId: number | null;
  lotNumber: string | null;
  warehouseId: number;
  warehouseName: string;
  transactionType: string;
  quantityDelta: number;
  unit: string;
  unitCostPerKg: number;
  referenceNumber: string;
  reason: string | null;
  effectiveDate: string;
}

export interface ReconciliationRow {
  stock: InventoryStockRow;
  ledgerQuantity: number;
  difference: number;
}

export interface MovementResult {
  id: number;
  movementNumber: string;
  inventoryType: InventoryType;
  quantityKg: number | null;
  quantityPieces: number | null;
  destinationBalance: number;
}

async function unwrap<T>(request: Promise<{ data: ApiResponse<T> }>): Promise<T> {
  const { data } = await request;
  return data.data;
}

export function loadInventoryLookups(): Promise<InventoryLookups> {
  return unwrap(http.get<ApiResponse<InventoryLookups>>('/inventory/lookups'));
}

export function loadInventoryBalances(filters: {
  inventoryType?: InventoryType;
  warehouseId?: number;
  search?: string;
}): Promise<InventoryStockRow[]> {
  return unwrap(http.get<ApiResponse<InventoryStockRow[]>>('/inventory/balances', { params: filters }));
}

export function loadInventoryLedger(filters: {
  inventoryType?: InventoryType;
  itemId?: number;
  lotId?: number;
  warehouseId?: number;
  fromDate?: string;
  toDate?: string;
}): Promise<InventoryLedgerRow[]> {
  return unwrap(http.get<ApiResponse<InventoryLedgerRow[]>>('/inventory/ledger', { params: filters }));
}

export function loadInventoryReconciliation(filters: {
  inventoryType?: InventoryType;
  warehouseId?: number;
}): Promise<ReconciliationRow[]> {
  return unwrap(http.get<ApiResponse<ReconciliationRow[]>>('/inventory/reconciliation', { params: filters }));
}

export function transferInventory(input: {
  inventoryType: InventoryType;
  itemId: number;
  lotId: number | null;
  sourceWarehouseId: number;
  destinationWarehouseId: number;
  quantityKg: number | null;
  quantityPieces: number | null;
  effectiveDate: string;
  reason: string;
}): Promise<MovementResult> {
  return unwrap(http.post<ApiResponse<MovementResult>>('/inventory/transfers', input));
}

export function adjustInventory(input: {
  inventoryType: InventoryType;
  itemId: number;
  lotId: number | null;
  warehouseId: number;
  countedQuantityKg: number | null;
  countedPieces: number | null;
  unitCostPerKg?: number | null;
  effectiveDate: string;
  reason: string;
}): Promise<MovementResult> {
  return unwrap(http.post<ApiResponse<MovementResult>>('/inventory/adjustments', input));
}
