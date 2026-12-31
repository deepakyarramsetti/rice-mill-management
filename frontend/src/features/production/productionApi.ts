import { http } from '../../api/http';

interface ApiResponse<T> {
  success: boolean;
  data: T;
}

export interface MasterOption {
  id: number;
  code: string;
  name: string;
}

export interface PaddyLotOption {
  id: number;
  lotNumber: string;
  warehouseId: number;
  varietyName: string;
  warehouseName: string;
  availableKg: number;
  purchaseId: number;
}

export interface ProductionLookups {
  paddyLots: PaddyLotOption[];
  warehouses: MasterOption[];
  products: MasterOption[];
  packaging: MasterOption[];
  grades: MasterOption[];
  machines: MasterOption[];
  packagingStock: { packagingId: number; warehouseId: number; packagingName: string; warehouseName: string; pieces: number }[];
}

export interface ProductionOutput {
  id?: number;
  category: string;
  productId: number;
  productCode?: string;
  productName?: string;
  quantityKg: number;
  gradeId: number | null;
  gradeName?: string | null;
  bagCount: number;
  packagingId: number | null;
  bagTypeId?: number | null;
  bagTypeName?: string | null;
  packagingPieces: number;
  nrvPerKg: number | null;
  allocatedCost?: number;
  unitCost?: number;
}

export interface ProductionExpense {
  id?: number;
  category: string;
  description: string;
  amount: number;
}

export interface ProductionBatch {
  id: number;
  batchNumber: string;
  productionDate: string;
  status: string;
  paddyLotId: number | null;
  lotNumber: string;
  varietyName: string;
  inputWarehouseId: number;
  inputWarehouseName: string;
  outputWarehouseId: number;
  outputWarehouseName: string;
  paddyInputKg: number;
  productionLine: string | null;
  machineId: number | null;
  machineName: string | null;
  operatorName: string;
  startedAt: string | null;
  endedAt: string | null;
  remarks: string | null;
  processLossKg: number;
  totalOutputKg: number;
  massBalanceDifferenceKg: number | null;
  toleranceKg: number;
  riceYieldPercent: number | null;
  byproductYieldPercent: number | null;
  processLossPercent: number | null;
  costAllocationMethod: string;
  paddyCostAmount: number;
  expenseCostAmount: number;
  totalCostAmount: number;
  toleranceReviewReason: string | null;
  completedAt: string | null;
  cmrPaddyLotId: number | null;
  cmrAgreementId: number | null;
  cmrTargetOtrPercent: number | null;
  cmrActualOtrPercent: number | null;
  outputs: ProductionOutput[];
  expenses: ProductionExpense[];
}

export type BatchSummary = Pick<ProductionBatch,
  'id' | 'batchNumber' | 'productionDate' | 'status' | 'lotNumber' | 'varietyName' |
  'paddyInputKg' | 'totalOutputKg' | 'processLossKg' | 'massBalanceDifferenceKg' |
  'cmrAgreementId' | 'cmrTargetOtrPercent' | 'cmrActualOtrPercent' |
  'riceYieldPercent' | 'byproductYieldPercent' | 'processLossPercent' | 'totalCostAmount'> & {
    bagCount: number;
  };

export interface ProductionReportRow {
  productionDate: string;
  machineName: string;
  batchCount: number;
  paddyInputKg: number;
  totalOutputKg: number;
  averageRiceYieldPercent: number | null;
  averageByproductYieldPercent: number | null;
  averageProcessLossPercent: number | null;
  totalBatchCost: number;
}

async function unwrap<T>(request: Promise<{ data: ApiResponse<T> }>): Promise<T> {
  const { data } = await request;
  return data.data;
}

export function loadProductionLookups(): Promise<ProductionLookups> {
  return unwrap(http.get<ApiResponse<ProductionLookups>>('/production/lookups'));
}

export function loadProductionBatches(): Promise<BatchSummary[]> {
  return unwrap(http.get<ApiResponse<BatchSummary[]>>('/production'));
}

export function loadProductionBatch(id: number): Promise<ProductionBatch> {
  return unwrap(http.get<ApiResponse<ProductionBatch>>(`/production/${id}`));
}

export function loadProductionReport(): Promise<ProductionReportRow[]> {
  return unwrap(http.get<ApiResponse<ProductionReportRow[]>>('/production/reports'));
}

export function createProductionBatch(input: {
  productionDate: string;
  paddyLotId: number;
  inputWarehouseId: number;
  outputWarehouseId: number;
  paddyInputKg: number;
  productionLine: string;
  machineId: number | null;
  operatorName: string;
  remarks: string;
}): Promise<ProductionBatch> {
  return unwrap(http.post<ApiResponse<ProductionBatch>>('/production', input));
}

export function saveProductionOutputs(id: number, outputs: ProductionOutput[]): Promise<ProductionBatch> {
  return unwrap(http.put<ApiResponse<ProductionBatch>>(`/production/${id}/outputs`, { outputs }));
}

export function saveProductionExpenses(id: number, expenses: ProductionExpense[]): Promise<ProductionBatch> {
  return unwrap(http.put<ApiResponse<ProductionBatch>>(`/production/${id}/expenses`, { expenses }));
}

export function completeProductionBatch(
  id: number,
  input: { processLossKg: number; costAllocationMethod: 'WEIGHT' | 'NRV'; toleranceReviewReason: string },
): Promise<ProductionBatch> {
  return unwrap(http.post<ApiResponse<ProductionBatch>>(`/production/${id}/complete`, input));
}

export function cancelProductionBatch(id: number, reason: string): Promise<ProductionBatch> {
  return unwrap(http.post<ApiResponse<ProductionBatch>>(`/production/${id}/cancel`, { reason }));
}
