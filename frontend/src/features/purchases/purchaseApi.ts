import { http } from '../../api/http';

export interface ApiResponse<T> { data: T }
export interface MasterLookup { id: number; code: string; name: string }
export interface PurchaseLookups {
  suppliers: MasterLookup[];
  brokers: MasterLookup[];
  varieties: MasterLookup[];
  grades: MasterLookup[];
  paddyWarehouses: MasterLookup[];
  charges: MasterLookup[];
}
export interface PurchaseItem {
  lineNumber: number;
  varietyId: number;
  varietyCode: string;
  varietyName: string;
  expectedQuantityKg: number;
  rate: number;
  rateUnit: string;
  bagWeightKg: number | null;
  bagCount: number | null;
  finalWeightKg: number | null;
  payableWeightKg: number | null;
  rateDeduction: number | null;
  baseAmount: number | null;
  deductionAmount: number | null;
}
export interface Weighment {
  id: number;
  weighmentNumber: string;
  sequenceNumber: number;
  weightType: 'LOADED' | 'EMPTY';
  weightKg: number;
  weighedAt: string;
  operatorUserId: number;
  operatorName: string;
  remarks: string | null;
  tareWarning: boolean;
}
export interface QualityInspection {
  decision: 'PENDING' | 'ACCEPT' | 'REJECT';
  rejectionReason: string | null;
  moisturePercent: number;
  foreignMaterialPercent: number;
  damagedGrainPercent: number;
  gradeId: number | null;
  rateDeductionPerKg: number;
  weightDeductionPercent: number;
  matchedRules: string;
  remarks: string | null;
  inspectedAt: string;
  inspectorName: string;
}
export interface PurchaseDetail {
  id: number;
  purchaseNumber: string;
  purchaseDate: string;
  supplierId: number;
  supplierCode: string;
  supplierName: string;
  supplierType: string | null;
  brokerId: number | null;
  brokerCode: string | null;
  brokerName: string | null;
  vehicleNumber: string;
  driverName: string | null;
  driverMobile: string | null;
  expectedQuantityKg: number;
  status: string;
  remarks: string | null;
  rejectionReason: string | null;
  unloadWarehouseId: number | null;
  warehouseCode: string | null;
  warehouseName: string | null;
  grossWeightKg: number | null;
  tareWeightKg: number | null;
  netWeightKg: number | null;
  weightDeductionKg: number;
  qualityRateDeduction: number;
  baseAmount: number | null;
  chargeAmount: number;
  deductionAmount: number;
  payableAmount: number | null;
  brokerCommissionBasis: string | null;
  brokerCommissionRate: number | null;
  brokerCommissionBase: number | null;
  brokerCommissionAmount: number | null;
  brokerCommissionStatus: string | null;
  items: PurchaseItem[];
  weighments: Weighment[];
  qualityInspection: QualityInspection | null;
  charges: Array<{ code: string; name: string; rateBasis: string; borneBy: string; rate: number; amount: number }>;
  lots: Array<{
    id: number; lotNumber: string; purchaseItemId: number; varietyId: number; varietyCode: string;
    varietyName: string; warehouseId: number; warehouseCode: string; warehouseName: string;
    receivedQuantityKg: number; availableQuantityKg: number; reservedQuantityKg: number;
    consumedQuantityKg: number; status: string;
  }>;
}
export interface PurchaseSummary {
  id: number;
  purchaseNumber: string;
  purchaseDate: string;
  supplierCode: string;
  supplierName: string;
  vehicleNumber: string;
  expectedQuantityKg: number;
  netWeightKg: number | null;
  payableAmount: number | null;
  status: string;
}
export interface PurchasePage { items: PurchaseSummary[]; page: number; size: number; totalElements: number; totalPages: number }
export interface PaddyStock {
  warehouseId: number; warehouseCode: string; warehouseName: string; varietyId: number;
  varietyCode: string; varietyName: string; lotId: number; lotNumber: string; quantityKg: number;
}
export interface PaddyStockTransaction {
  id: number; transactionType: string; quantityDeltaKg: number; sourceType: string; sourceId: number;
  reason: string | null; occurredAt: string; lotNumber: string; varietyCode: string; varietyName: string;
  warehouseCode: string; warehouseName: string;
}
export interface QualityRule {
  id: number; code: string; name: string; metric: string; minimumValue: number;
  maximumValue: number; effectType: string; effectValue: number; active: boolean;
}
export interface QualityReportRow {
  id: number; purchaseNumber: string; purchaseDate: string; supplierCode: string; supplierName: string;
  vehicleNumber: string; decision: string; moisturePercent: number; foreignMaterialPercent: number;
  damagedGrainPercent: number; gradeCode: string | null; inspectorName: string; rateDeductionPerKg: number;
  weightDeductionPercent: number; matchedRules: string; lotNumbers: string | null; inspectedAt: string;
}
export interface WeighbridgeRow {
  purchaseId: number; purchaseNumber: string; purchaseDate: string; status: string; vehicleNumber: string;
  supplierCode: string; supplierName: string;
  firstWeighmentNumber: string | null; firstWeightType: string | null; firstWeightKg: number | null;
  firstWeighedAt: string | null; firstOperator: string | null; firstRemarks: string | null;
  secondWeighmentNumber: string | null; secondWeightType: string | null; secondWeightKg: number | null;
  secondWeighedAt: string | null; secondOperator: string | null; secondRemarks: string | null;
  grossWeightKg: number | null; tareWeightKg: number | null; netWeightKg: number | null;
}
export interface BrokerCommissionRow {
  id: number; purchaseId: number; purchaseNumber: string; purchaseDate: string; vehicleNumber: string;
  brokerCode: string; brokerName: string; supplierName: string; commissionBasis: string;
  commissionRate: number; calculationBase: number; commissionAmount: number; status: string;
}
export interface PurchaseDraft {
  purchaseDate: string; supplierId: number; brokerId: number | null; vehicleNumber: string;
  driverName: string; driverMobile: string; remarks: string;
  items: Array<{
    varietyId: number; expectedQuantityKg: number; rate: number; rateUnit: string;
    bagWeightKg: number | null; bagCount: number | null; rateConfirmed: boolean;
  }>;
  chargeCodes: string[];
  chargeValues: Array<{ code: string; rate: number; confirmed: boolean; confirmationReason: string | null }>;
}

export interface PreviousPurchaseRate {
  purchaseDate: string;
  purchaseNumber: string;
  rate: number;
  rateUnit: string;
  bagWeightKg: number | null;
}

export async function fetchPurchaseLookups(): Promise<PurchaseLookups> {
  const { data } = await http.get<ApiResponse<PurchaseLookups>>('/purchases/lookups');
  return data.data;
}

export async function fetchPreviousPurchaseRate(supplierId: number, varietyId: number,
                                                purchaseDate: string): Promise<PreviousPurchaseRate | null> {
  const { data } = await http.get<ApiResponse<PreviousPurchaseRate | null>>('/purchases/rate-reference', {
    params: { supplierId, varietyId, purchaseDate },
  });
  return data.data;
}

export async function fetchPurchases(filters: {
  search: string; status: string; supplierId: string; fromDate: string; toDate: string;
}): Promise<PurchasePage> {
  const { data } = await http.get<ApiResponse<PurchasePage>>('/purchases', {
    params: {
      page: 0, size: 50, search: filters.search, status: filters.status || undefined,
      supplierId: filters.supplierId || undefined, fromDate: filters.fromDate || undefined,
      toDate: filters.toDate || undefined,
    },
  });
  return data.data;
}

export async function fetchPurchase(id: number): Promise<PurchaseDetail> {
  const { data } = await http.get<ApiResponse<PurchaseDetail>>(`/purchases/${id}`);
  return data.data;
}

export async function fetchWeighbridge(filters: {
  search: string; status: string; supplierId: string; fromDate: string; toDate: string;
}): Promise<WeighbridgeRow[]> {
  const { data } = await http.get<ApiResponse<WeighbridgeRow[]>>('/weighbridge', {
    params: {
      search: filters.search, status: filters.status || undefined,
      supplierId: filters.supplierId || undefined, fromDate: filters.fromDate || undefined,
      toDate: filters.toDate || undefined,
    },
  });
  return data.data;
}

export async function fetchBrokerCommissions(filters: {
  brokerId: string; fromDate: string; toDate: string;
}): Promise<BrokerCommissionRow[]> {
  const { data } = await http.get<ApiResponse<BrokerCommissionRow[]>>('/broker-commissions', {
    params: {
      brokerId: filters.brokerId || undefined, fromDate: filters.fromDate || undefined,
      toDate: filters.toDate || undefined,
    },
  });
  return data.data;
}

export async function createPurchase(draft: PurchaseDraft): Promise<PurchaseDetail> {
  const { data } = await http.post<ApiResponse<PurchaseDetail>>('/purchases', draft);
  return data.data;
}

export async function updatePurchase(id: number, draft: PurchaseDraft): Promise<PurchaseDetail> {
  const { data } = await http.put<ApiResponse<PurchaseDetail>>(`/purchases/${id}`, draft);
  return data.data;
}

export async function transitionPurchase(id: number, action: string, body?: unknown): Promise<PurchaseDetail> {
  const { data } = await http.post<ApiResponse<PurchaseDetail>>(`/purchases/${id}/${action}`, body ?? {});
  return data.data;
}

export async function modifyWeighment(
  purchaseId: number, weighmentId: number, request: { weightKg: number; reason: string },
): Promise<PurchaseDetail> {
  const { data } = await http.put<ApiResponse<PurchaseDetail>>(
    `/purchases/${purchaseId}/weighments/${weighmentId}`, request,
  );
  return data.data;
}

export async function fetchPaddyStock(): Promise<PaddyStock[]> {
  const { data } = await http.get<ApiResponse<PaddyStock[]>>('/stock/paddy');
  return data.data;
}

export async function fetchPaddyStockTransactions(): Promise<PaddyStockTransaction[]> {
  const { data } = await http.get<ApiResponse<PaddyStockTransaction[]>>('/stock/paddy/transactions');
  return data.data;
}

export async function fetchQualityRules(): Promise<QualityRule[]> {
  const { data } = await http.get<ApiResponse<QualityRule[]>>('/quality-rules');
  return data.data;
}

export async function fetchQualityReport(filters: {
  supplierId: string; lotNumber: string; fromDate: string; toDate: string;
}): Promise<QualityReportRow[]> {
  const { data } = await http.get<ApiResponse<QualityReportRow[]>>('/quality-inspections', {
    params: {
      supplierId: filters.supplierId || undefined,
      lotNumber: filters.lotNumber || undefined,
      fromDate: filters.fromDate || undefined,
      toDate: filters.toDate || undefined,
    },
  });
  return data.data;
}

export async function createQualityRule(rule: Omit<QualityRule, 'id' | 'active'>): Promise<QualityRule> {
  const { data } = await http.post<ApiResponse<QualityRule>>('/quality-rules', rule);
  return data.data;
}

export async function deactivateQualityRule(id: number): Promise<void> {
  await http.delete(`/quality-rules/${id}`);
}
