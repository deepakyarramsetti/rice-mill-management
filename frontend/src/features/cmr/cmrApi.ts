import { http } from '../../api/http';

interface ApiResponse<T> {
  success: boolean;
  data: T;
}

export interface CmrMasterOption {
  id: number;
  code: string;
  name: string;
}

export interface CmrLookups {
  varieties: CmrMasterOption[];
  warehouses: CmrMasterOption[];
  products: CmrMasterOption[];
  machines: CmrMasterOption[];
}

export interface CmrEntitlement {
  outputCategory: string;
  clientPercent: number;
}

export interface CmrAgreement {
  id: number;
  agreementNumber: string;
  ownerName: string;
  ownerCode: string;
  ownerContact: string | null;
  targetOtrPercent: number;
  millingChargePerQuintal: number;
  active: boolean;
  paddyAvailableKg: number;
  productAvailableKg: number;
  chargesOutstanding: number;
  entitlements: CmrEntitlement[];
}

export interface CmrPaddyLot {
  id: number;
  agreementId: number;
  agreementNumber: string;
  ownerName: string;
  lotNumber: string;
  varietyId: number;
  varietyName: string;
  warehouseId: number;
  warehouseName: string;
  receivedKg: number;
  availableKg: number;
  consumedKg: number;
  status: string;
}

export interface CmrStockMovement {
  id: number;
  occurredAt: string;
  transactionType: string;
  agreementId: number;
  agreementNumber: string;
  itemReference: string;
  itemName: string;
  warehouseName: string;
  quantityDeltaKg: number;
  sourceReference: string;
}

export interface CmrProductStock {
  agreementId: number;
  agreementNumber: string;
  ownerName: string;
  warehouseId: number;
  warehouseName: string;
  productId: number;
  productCode: string;
  productName: string;
  quantityKg: number;
}

export interface CmrDelivery {
  id: number;
  deliveryNumber: string;
  deliveryDate: string;
  agreementId: number;
  agreementNumber: string;
  ownerName: string;
  receiptReference: string;
  remarks: string | null;
  quantityKg: number;
}

export interface CmrCharge {
  id: number;
  agreementId: number;
  agreementNumber: string;
  ownerName: string;
  productionBatchId: number;
  batchNumber: string;
  chargeDate: string;
  inputQuantityKg: number;
  ratePerQuintal: number;
  amount: number;
  settledAmount: number;
  outstandingAmount: number;
}

export interface CmrChargeReceipt {
  id: number;
  receiptNumber: string;
  agreementId: number;
  receiptDate: string;
  amount: number;
  paymentMode: string;
  referenceNumber: string | null;
}

async function unwrap<T>(request: Promise<{ data: ApiResponse<T> }>): Promise<T> {
  const { data } = await request;
  return data.data;
}

export function loadCmrStatus(): Promise<{ enabled: boolean }> {
  return unwrap(http.get<ApiResponse<{ enabled: boolean }>>('/cmr/status'));
}

export function loadCmrLookups(): Promise<CmrLookups> {
  return unwrap(http.get<ApiResponse<CmrLookups>>('/cmr/lookups'));
}

export function loadCmrAgreements(): Promise<CmrAgreement[]> {
  return unwrap(http.get<ApiResponse<CmrAgreement[]>>('/cmr/agreements'));
}

export function createCmrAgreement(input: {
  agreementNumber: string;
  ownerName: string;
  ownerCode: string;
  ownerContact: string;
  targetOtrPercent: number;
  millingChargePerQuintal: number;
  entitlements: CmrEntitlement[];
}): Promise<CmrAgreement> {
  return unwrap(http.post<ApiResponse<CmrAgreement>>('/cmr/agreements', input));
}

export function loadCmrPaddyStock(): Promise<CmrPaddyLot[]> {
  return unwrap(http.get<ApiResponse<CmrPaddyLot[]>>('/cmr/paddy-stock'));
}

export function loadCmrPaddyLedger(): Promise<CmrStockMovement[]> {
  return unwrap(http.get<ApiResponse<CmrStockMovement[]>>('/cmr/paddy-ledger'));
}

export function receiveCmrPaddy(input: {
  agreementId: number;
  lotNumber: string;
  varietyId: number;
  warehouseId: number;
  receivedDate: string;
  quantityKg: number;
  remarks: string;
}): Promise<CmrPaddyLot> {
  return unwrap(http.post<ApiResponse<CmrPaddyLot>>('/cmr/paddy-receipts', input));
}

export function createCmrBatch(input: {
  productionDate: string;
  cmrPaddyLotId: number;
  inputWarehouseId: number;
  outputWarehouseId: number;
  paddyInputKg: number;
  productionLine: string;
  machineId: number | null;
  operatorName: string;
  remarks: string;
}): Promise<{ id: number; batchNumber: string }> {
  return unwrap(http.post<ApiResponse<{ id: number; batchNumber: string }>>('/cmr/batches', input));
}

export function loadCmrProductStock(): Promise<CmrProductStock[]> {
  return unwrap(http.get<ApiResponse<CmrProductStock[]>>('/cmr/product-stock'));
}

export function loadCmrProductLedger(): Promise<CmrStockMovement[]> {
  return unwrap(http.get<ApiResponse<CmrStockMovement[]>>('/cmr/product-ledger'));
}

export function loadCmrDeliveries(): Promise<CmrDelivery[]> {
  return unwrap(http.get<ApiResponse<CmrDelivery[]>>('/cmr/deliveries'));
}

export function postCmrDelivery(input: {
  agreementId: number;
  deliveryDate: string;
  receiptReference: string;
  remarks: string;
  lines: { productId: number; warehouseId: number; quantityKg: number }[];
}): Promise<CmrDelivery> {
  return unwrap(http.post<ApiResponse<CmrDelivery>>('/cmr/deliveries', input));
}

export function loadCmrCharges(): Promise<CmrCharge[]> {
  return unwrap(http.get<ApiResponse<CmrCharge[]>>('/cmr/charges'));
}

export function loadCmrChargeReceipts(): Promise<CmrChargeReceipt[]> {
  return unwrap(http.get<ApiResponse<CmrChargeReceipt[]>>('/cmr/charge-receipts'));
}

export function recordCmrChargeReceipt(input: {
  agreementId: number;
  receiptDate: string;
  amount: number;
  paymentMode: string;
  referenceNumber: string;
}): Promise<CmrChargeReceipt> {
  return unwrap(http.post<ApiResponse<CmrChargeReceipt>>('/cmr/charge-receipts', input));
}
