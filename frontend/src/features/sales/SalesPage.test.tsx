import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { useAuthStore } from '../auth/authStore';
import SalesPage from './SalesPage';

const api = vi.hoisted(() => ({
  cancelSalesOrder: vi.fn(),
  createSalesOrder: vi.fn(),
  loadSalesInvoice: vi.fn(),
  loadSalesInvoices: vi.fn(),
  loadSalesLookups: vi.fn(),
  loadSalesOrder: vi.fn(),
  loadSalesOrders: vi.fn(),
  loadSalesDispatches: vi.fn(),
  postSalesDispatch: vi.fn(),
  postSalesReturn: vi.fn(),
  updateMillState: vi.fn(),
  updateSalesInvoiceDraft: vi.fn(),
  finalizeSalesInvoice: vi.fn(),
  cancelSalesDispatch: vi.fn(),
}));

vi.mock('./salesApi', () => api);

describe('SalesPage draft invoice list', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    useAuthStore.setState({
      accessToken: 'test-token',
      user: {
        username: 'test',
        displayName: 'Test',
        permissions: ['SALES_VIEW'],
        passwordChangeRequired: false,
      },
      initialized: true,
    });
    api.loadSalesLookups.mockResolvedValue({
      customers: [], products: [], warehouses: [], grades: [], millStateCode: null,
    });
    api.loadSalesOrders.mockResolvedValue([]);
    api.loadSalesInvoices.mockResolvedValue([{
      id: 12,
      invoiceNumber: null,
      invoiceDate: null,
      customerName: 'Test Customer',
      totalAmount: 100,
      status: 'DRAFT',
      dispatchNumber: 'DIS-1',
    }]);
  });

  it('identifies pending drafts without an invoice number or date', async () => {
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={queryClient}>
        <SalesPage />
      </QueryClientProvider>,
    );

    expect(await screen.findByText('Pending drafts: DRAFT #12')).toBeInTheDocument();
    expect(screen.getByText('DRAFT #12')).toBeInTheDocument();
    expect(screen.getByText('—')).toBeInTheDocument();
  });
});
