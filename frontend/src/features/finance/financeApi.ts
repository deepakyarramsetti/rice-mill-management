import { http } from '../../api/http';

interface ApiResponse<T> {
  data: T;
}

export interface FinanceOption {
  id: number;
  code: string;
  name: string;
}

export interface FinanceLookups {
  suppliers: FinanceOption[];
  brokers: FinanceOption[];
  customers: FinanceOption[];
  paymentModes: string[];
  expenseCategories: string[];
  inProgressBatches: Array<{ id: number; batchNumber: string }>;
}

export interface DocumentBalance {
  id: number;
  documentNumber: string;
  documentDate: string;
  originalAmount: number;
  outstandingAmount: number;
}

export interface PaymentSummary {
  id: number;
  partyId: number;
  paymentNumber: string;
  partyName: string;
  paymentDate: string;
  amount: number;
  paymentMode: string;
  referenceNumber: string | null;
  allocatedAmount: number;
  unallocatedAmount: number;
}

export interface ExpenseSummary {
  id: number;
  expenseNumber: string;
  expenseDate: string;
  category: string;
  amount: number;
  paymentMode: string;
  vendor: string | null;
  description: string;
  remarks: string | null;
  productionBatchId: number | null;
  productionBatchNumber: string | null;
}

export interface OutstandingSummary {
  id: number;
  code: string;
  name: string;
  balance: number;
}

export interface AgeingSummary {
  id: number;
  code: string;
  name: string;
  days0To30: number;
  days31To60: number;
  days61To90: number;
  days90Plus: number;
}

export interface CashBookEntry {
  id: number;
  entryDate: string;
  entryType: string;
  reference: string;
  partyName: string;
  paymentMode: string;
  debit: number;
  credit: number;
}

export interface GstReportLine {
  documentType: 'INVOICE' | 'SALES_RETURN';
  documentNumber: string;
  invoiceNumber: string | null;
  documentDate: string;
  customerName: string;
  customerGstin: string | null;
  supplyType: 'B2B' | 'B2C';
  placeOfSupplyStateCode: string | null;
  hsnCode: string;
  quantityKg: number;
  taxRate: number;
  taxableAmount: number;
  cgstAmount: number;
  sgstAmount: number;
  igstAmount: number;
  totalAmount: number;
}

export interface GstReport {
  fromDate: string;
  toDate: string;
  lineCount: number;
  taxableAmount: number;
  cgstAmount: number;
  sgstAmount: number;
  igstAmount: number;
  totalAmount: number;
  lines: GstReportLine[];
}

export interface Allocation {
  documentId: number;
  amount: number;
}

export interface PaymentRequest {
  partyId: number;
  date: string;
  amount: number;
  paymentMode: string;
  referenceNumber: string;
  remarks: string;
  allocations: Allocation[];
}

export interface ExpenseRequest {
  expenseDate: string;
  category: string;
  amount: number;
  paymentMode: string;
  vendor: string;
  description: string;
  remarks: string;
  productionBatchId: number | null;
}

export interface FinanceReportFilter {
  fromDate?: string;
  toDate?: string;
  limit?: number;
}

async function get<T>(url: string, params?: object) {
  const response = await http.get<ApiResponse<T>>(url, { params });
  return response.data.data;
}

async function post<T>(url: string, body: unknown) {
  const response = await http.post<ApiResponse<T>>(url, body);
  return response.data.data;
}

export const loadFinanceLookups = () => get<FinanceLookups>('/finance/lookups');
export const loadSupplierPayments = (filters?: FinanceReportFilter) =>
  get<PaymentSummary[]>('/finance/supplier-payments', filters);
export const loadBrokerPayments = (filters?: FinanceReportFilter) =>
  get<PaymentSummary[]>('/finance/broker-payments', filters);
export const loadCustomerReceipts = (filters?: FinanceReportFilter) =>
  get<PaymentSummary[]>('/finance/customer-receipts', filters);
export const allocateSupplierPayment = (id: number, allocations: Allocation[]) =>
  post<PaymentSummary>(`/finance/supplier-payments/${id}/allocations`, { allocations });
export const allocateBrokerPayment = (id: number, allocations: Allocation[]) =>
  post<PaymentSummary>(`/finance/broker-payments/${id}/allocations`, { allocations });
export const allocateCustomerReceipt = (id: number, allocations: Allocation[]) =>
  post<PaymentSummary>(`/finance/customer-receipts/${id}/allocations`, { allocations });
export const loadSupplierPayables = (supplierId: number) =>
  get<DocumentBalance[]>('/finance/supplier-payables', { supplierId });
export const loadBrokerPayables = (brokerId: number) =>
  get<DocumentBalance[]>('/finance/broker-payables', { brokerId });
export const loadCustomerReceivables = (customerId: number) =>
  get<DocumentBalance[]>('/finance/customer-receivables', { customerId });
export const createSupplierPayment = (request: PaymentRequest) =>
  post<PaymentSummary>('/finance/supplier-payments', {
    supplierId: request.partyId,
    paymentDate: request.date,
    amount: request.amount,
    paymentMode: request.paymentMode,
    referenceNumber: request.referenceNumber,
    remarks: request.remarks,
    allocations: request.allocations,
  });
export const createBrokerPayment = (request: PaymentRequest) =>
  post<PaymentSummary>('/finance/broker-payments', {
    brokerId: request.partyId,
    paymentDate: request.date,
    amount: request.amount,
    paymentMode: request.paymentMode,
    referenceNumber: request.referenceNumber,
    remarks: request.remarks,
    allocations: request.allocations,
  });
export const createCustomerReceipt = (request: PaymentRequest) =>
  post<PaymentSummary>('/finance/customer-receipts', {
    customerId: request.partyId,
    receiptDate: request.date,
    amount: request.amount,
    paymentMode: request.paymentMode,
    referenceNumber: request.referenceNumber,
    remarks: request.remarks,
    allocations: request.allocations,
  });
export const createFinanceExpense = (request: ExpenseRequest) => post<ExpenseSummary>('/finance/expenses', request);
export const loadExpenses = (filters?: FinanceReportFilter) => get<ExpenseSummary[]>('/finance/expenses', filters);
export const loadSupplierOutstanding = () => get<OutstandingSummary[]>('/finance/outstanding/suppliers');
export const loadCustomerOutstanding = () => get<OutstandingSummary[]>('/finance/outstanding/customers');
export const loadSupplierAgeing = (asOf?: string) =>
  get<AgeingSummary[]>('/finance/ageing/suppliers', asOf ? { asOf } : undefined);
export const loadCustomerAgeing = (asOf?: string) =>
  get<AgeingSummary[]>('/finance/ageing/customers', asOf ? { asOf } : undefined);
export const loadCashBook = (fromDate: string, toDate: string) =>
  get<CashBookEntry[]>('/finance/cash-book', { fromDate, toDate, limit: 1000 });
export const loadGstReport = (fromDate: string, toDate: string) =>
  get<GstReport>('/finance/gst-report', { fromDate, toDate, limit: 5000 });
