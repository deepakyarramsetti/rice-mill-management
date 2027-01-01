import { http } from '../../api/http';

interface ApiResponse<T> {
  success: boolean;
  data: T;
}

export interface SalesOption {
  id: number;
  code: string;
  name: string;
}

export interface SalesProductOption extends SalesOption {
  hsnCode: string;
}

export interface SalesLookups {
  customers: SalesOption[];
  products: SalesProductOption[];
  warehouses: SalesOption[];
  grades: SalesOption[];
  millStateCode: string | null;
}

export interface SalesOrderLine {
  id: number;
  productId: number;
  productCode: string;
  productName: string;
  gradeId: number | null;
  gradeName: string | null;
  warehouseId: number;
  warehouseName: string;
  quantityKg: number;
  dispatchedQuantityKg: number;
  ratePerKg: number;
  discountAmount: number;
  hsnCode: string;
  taxRate: number;
  taxableAmount: number;
  taxAmount: number;
  lineTotal: number;
}

export interface SalesOrder {
  id: number;
  orderNumber: string;
  customerId: number;
  customerName: string;
  orderDate: string;
  status: string;
  totalAmount: number;
  dispatchedQuantityKg: number;
  lines: SalesOrderLine[];
}

export interface SalesOrderSummary {
  id: number;
  orderNumber: string;
  customerName: string;
  orderDate: string;
  status: string;
  totalAmount: number;
  invoiceCount: number;
}

export interface SalesInvoiceSummary {
  id: number;
  invoiceNumber: string | null;
  invoiceDate: string | null;
  customerName: string;
  totalAmount: number;
  status: string;
  dispatchNumber: string;
}

export interface SalesDispatchSummary {
  id: number;
  dispatchNumber: string;
  dispatchDate: string;
  orderNumber: string;
  customerName: string;
  vehicleNumber: string;
  driverName: string | null;
  netWeightKg: number;
  ewayBillNumber: string | null;
  invoiceNumber: string | null;
  invoiceTotal: number;
}

export interface SalesInvoiceLine {
  id: number;
  productCode: string;
  productName: string;
  warehouseId: number;
  warehouseName: string;
  hsnCode: string;
  quantityKg: number;
  ratePerKg: number;
  discountAmount: number;
  taxableAmount: number;
  taxRate: number;
  cgstRate: number;
  sgstRate: number;
  igstRate: number;
  cgstAmount: number;
  sgstAmount: number;
  igstAmount: number;
  lineTotal: number;
  returnableQuantityKg: number;
}

export interface InvoicePrintSeller {
  name: string | null;
  address: string | null;
  gstin: string | null;
  stateCode: string | null;
  phone: string | null;
  bankName: string | null;
  bankAccountNumber: string | null;
  bankIfsc: string | null;
  logoDataUrl: string | null;
}

export interface InvoicePrintBuyer {
  name: string | null;
  address: string | null;
  gstin: string | null;
  stateName: string | null;
  stateCode: string | null;
}

export interface SalesInvoice {
  id: number;
  invoiceNumber: string | null;
  invoiceDate: string | null;
  customerName: string | null;
  customerGstin: string | null;
  customerStateCode: string;
  millStateCode: string;
  subtotalAmount: number;
  discountAmount: number;
  taxableAmount: number;
  cgstAmount: number;
  sgstAmount: number;
  igstAmount: number;
  roundOffAmount: number;
  totalAmount: number;
  dispatchId: number;
  dispatchNumber: string;
  vehicleNumber: string;
  ewayBillNumber: string | null;
  status: 'DRAFT' | 'POSTED' | 'CANCELLED';
  remarks: string | null;
  printDetails: {
    seller: InvoicePrintSeller;
    buyer: InvoicePrintBuyer;
    snapshotAvailable: boolean;
  };
  amountInWords: string;
  lines: SalesInvoiceLine[];
}

async function unwrap<T>(request: Promise<{ data: ApiResponse<T> }>): Promise<T> {
  const { data } = await request;
  return data.data;
}

export function loadSalesLookups(): Promise<SalesLookups> {
  return unwrap(http.get<ApiResponse<SalesLookups>>('/sales/lookups'));
}

export function updateMillState(stateCode: string): Promise<{ stateCode: string }> {
  return unwrap(http.put<ApiResponse<{ stateCode: string }>>('/sales/mill-state', { stateCode }));
}

export function loadSalesOrders(): Promise<SalesOrderSummary[]> {
  return unwrap(http.get<ApiResponse<SalesOrderSummary[]>>('/sales/orders'));
}

export function loadSalesOrder(id: number): Promise<SalesOrder> {
  return unwrap(http.get<ApiResponse<SalesOrder>>(`/sales/orders/${id}`));
}

export function createSalesOrder(input: {
  customerId: number;
  orderDate: string;
  deliveryDate: string | null;
  paymentTerms: string;
  remarks: string;
  lines: {
    productId: number;
    gradeId: number | null;
    warehouseId: number;
    quantityKg: number;
    ratePerKg: number;
    discountAmount: number;
  }[];
}): Promise<SalesOrder> {
  return unwrap(http.post<ApiResponse<SalesOrder>>('/sales/orders', input));
}

export function cancelSalesOrder(id: number, reason: string): Promise<SalesOrder> {
  return unwrap(http.post<ApiResponse<SalesOrder>>(`/sales/orders/${id}/cancel`, { reason }));
}

export function postSalesDispatch(id: number, input: {
  dispatchDate: string;
  vehicleNumber: string;
  driverName: string;
  grossWeightKg: number;
  tareWeightKg: number;
  ewayBillNumber: string;
  remarks: string;
  lines: { salesOrderLineId: number; quantityKg: number }[];
}): Promise<{ id: number; dispatchNumber: string; invoiceId: number; invoiceNumber: string | null; netWeightKg: number; orderStatus: string; invoiceTotal: number }> {
  return unwrap(http.post<ApiResponse<{ id: number; dispatchNumber: string; invoiceId: number; invoiceNumber: string | null; netWeightKg: number; orderStatus: string; invoiceTotal: number }>>(
    `/sales/orders/${id}/dispatches`, input,
  ));
}

export function loadSalesInvoices(): Promise<SalesInvoiceSummary[]> {
  return unwrap(http.get<ApiResponse<SalesInvoiceSummary[]>>('/sales/invoices'));
}

export function loadSalesDispatches(): Promise<SalesDispatchSummary[]> {
  return unwrap(http.get<ApiResponse<SalesDispatchSummary[]>>('/sales/dispatches'));
}

export function loadSalesInvoice(id: number): Promise<SalesInvoice> {
  return unwrap(http.get<ApiResponse<SalesInvoice>>(`/sales/invoices/${id}`));
}

export function postSalesReturn(id: number, input: {
  returnDate: string;
  reason: string;
  lines: { invoiceLineId: number; quantityKg: number }[];
}): Promise<{ id: number; returnNumber: string; invoiceNumber: string; returnedQuantityKg: number; creditAmount: number }> {
  return unwrap(http.post<ApiResponse<{ id: number; returnNumber: string; invoiceNumber: string; returnedQuantityKg: number; creditAmount: number }>>(
    `/sales/invoices/${id}/returns`, input,
  ));
}

export function updateSalesInvoiceDraft(id: number, input: {
  remarks: string;
  lines: { invoiceLineId: number; ratePerKg: number; discountAmount: number }[];
}): Promise<SalesInvoice> {
  return unwrap(http.put<ApiResponse<SalesInvoice>>(`/sales/invoices/${id}/draft`, input));
}

export function finalizeSalesInvoice(id: number): Promise<SalesInvoice> {
  return unwrap(http.post<ApiResponse<SalesInvoice>>(`/sales/invoices/${id}/finalize`));
}

export function cancelSalesDispatch(id: number, reason: string): Promise<SalesInvoice> {
  return unwrap(http.post<ApiResponse<SalesInvoice>>(`/sales/dispatches/${id}/cancel`, { reason }));
}
