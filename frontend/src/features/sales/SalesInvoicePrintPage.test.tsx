import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import SalesInvoicePrintPage from './SalesInvoicePrintPage';

const api = vi.hoisted(() => ({
  loadSalesInvoice: vi.fn(),
}));

vi.mock('./salesApi', () => ({ loadSalesInvoice: api.loadSalesInvoice }));

const baseInvoice = () => ({
  id: 12,
  invoiceNumber: null,
  invoiceDate: null,
  customerName: 'Test Customer',
  customerGstin: '29ABCDE1234F1Z5',
  customerStateCode: '29',
  millStateCode: '29',
  subtotalAmount: 100,
  discountAmount: 0,
  taxableAmount: 100,
  cgstAmount: 2.5,
  sgstAmount: 2.5,
  igstAmount: 0,
  roundOffAmount: 0,
  totalAmount: 105,
  dispatchId: 3,
  dispatchNumber: 'DIS-1',
  vehicleNumber: 'TEST-1',
  ewayBillNumber: 'EWAY-1',
  status: 'DRAFT' as const,
  remarks: null,
  printDetails: {
    seller: {
      name: 'Test Mill',
      address: 'Seller address',
      gstin: '29ABCDE1234F1Z5',
      stateCode: '29',
      phone: '9876543210',
      bankName: 'Test Bank',
      bankAccountNumber: '12345678',
      bankIfsc: 'ABCD0123456',
      logoDataUrl: null,
    },
    buyer: {
      name: 'Test Customer',
      address: 'Buyer address',
      gstin: '29ABCDE1234F1Z5',
      stateName: 'Karnataka',
      stateCode: '29',
    },
    snapshotAvailable: false,
  },
  amountInWords: 'One Hundred Five Rupees Only',
  lines: [{
    id: 4,
    productCode: 'RICE',
    productName: 'Rice',
    warehouseId: 1,
    warehouseName: 'Main',
    hsnCode: '10063020',
    quantityKg: 10,
    ratePerKg: 10,
    discountAmount: 0,
    taxableAmount: 100,
    taxRate: 5,
    cgstRate: 2.5,
    sgstRate: 2.5,
    igstRate: 0,
    cgstAmount: 2.5,
    sgstAmount: 2.5,
    igstAmount: 0,
    lineTotal: 105,
    returnableQuantityKg: 10,
  }],
});

function renderInvoice() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={['/sales/invoices/12/print']}>
        <Routes>
          <Route path="/sales/invoices/:id/print" element={<SalesInvoicePrintPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('SalesInvoicePrintPage', () => {
  afterEach(() => cleanup());

  beforeEach(() => {
    vi.clearAllMocks();
    api.loadSalesInvoice.mockResolvedValue(baseInvoice());
  });

  it('prints drafts with a watermark and no final number or date', async () => {
    renderInvoice();

    expect(await screen.findByText('DRAFT', { exact: true })).toBeInTheDocument();
    expect(screen.getByText('DRAFT INVOICE')).toBeInTheDocument();
    expect(screen.getByText(/DRAFT #12/)).toBeInTheDocument();
    expect(screen.getByText(/Not finalized/)).toBeInTheDocument();
  });

  it('prints party details, place of supply, words, and separate CGST and SGST', async () => {
    renderInvoice();

    expect(await screen.findByRole('heading', { name: 'Test Mill' })).toBeInTheDocument();
    expect(screen.getByText('Seller address')).toBeInTheDocument();
    expect(screen.getByText('Buyer address')).toBeInTheDocument();
    expect(screen.getByText('Place of supply')).toBeInTheDocument();
    expect(screen.getAllByText('Karnataka (29)')).toHaveLength(1);
    expect(screen.getByText(/Amount in words: One Hundred Five Rupees Only/)).toBeInTheDocument();
    expect(screen.getAllByText('2.5% / ₹2.50')).toHaveLength(2);
    expect(screen.getAllByText('0% / ₹0.00')).toHaveLength(1);
    expect(screen.getByText('Authorised signatory')).toBeInTheDocument();
  });

  it('prints IGST for an inter-state invoice', async () => {
    api.loadSalesInvoice.mockResolvedValue({
      ...baseInvoice(),
      printDetails: {
        ...baseInvoice().printDetails,
        buyer: { ...baseInvoice().printDetails.buyer, stateName: 'Telangana', stateCode: '36' },
      },
      igstAmount: 18,
      cgstAmount: 0,
      sgstAmount: 0,
      lines: [{
        ...baseInvoice().lines[0],
        taxRate: 18,
        cgstRate: 0,
        sgstRate: 0,
        igstRate: 18,
        cgstAmount: 0,
        sgstAmount: 0,
        igstAmount: 18,
        lineTotal: 118,
      }],
    });
    renderInvoice();

    expect(await screen.findByText('Telangana (36)')).toBeInTheDocument();
    expect(screen.getByText('18% / ₹18.00')).toBeInTheDocument();
    expect(screen.getAllByText('0% / ₹0.00')).toHaveLength(2);
  });

  it('does not substitute current party details on a legacy finalized invoice', async () => {
    api.loadSalesInvoice.mockResolvedValue({
      ...baseInvoice(),
      status: 'POSTED',
      invoiceNumber: 'INV-1',
      invoiceDate: '2026-10-01',
      customerName: null,
      printDetails: {
        seller: {
          name: null, address: null, gstin: null, stateCode: '29', phone: null,
          bankName: null, bankAccountNumber: null, bankIfsc: null, logoDataUrl: null,
        },
        buyer: { name: null, address: null, gstin: null, stateName: null, stateCode: '29' },
        snapshotAvailable: false,
      },
    });
    renderInvoice();

    expect(await screen.findByText(/Historical party details were not captured/)).toBeInTheDocument();
    expect(screen.getAllByText('Not recorded').length).toBeGreaterThan(0);
    expect(screen.queryByText('Test Mill')).not.toBeInTheDocument();
    expect(screen.queryByText('Buyer address')).not.toBeInTheDocument();
  });
});
