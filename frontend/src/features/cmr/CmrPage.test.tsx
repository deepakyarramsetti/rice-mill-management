import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { useAuthStore } from '../auth/authStore';
import CmrPage from './CmrPage';

const api = vi.hoisted(() => ({
  createCmrAgreement: vi.fn(),
  createCmrBatch: vi.fn(),
  loadCmrAgreements: vi.fn(),
  loadCmrCharges: vi.fn(),
  loadCmrChargeReceipts: vi.fn(),
  loadCmrDeliveries: vi.fn(),
  loadCmrLookups: vi.fn(),
  loadCmrPaddyLedger: vi.fn(),
  loadCmrPaddyStock: vi.fn(),
  loadCmrProductLedger: vi.fn(),
  loadCmrProductStock: vi.fn(),
  loadCmrStatus: vi.fn(),
  postCmrDelivery: vi.fn(),
  receiveCmrPaddy: vi.fn(),
  recordCmrChargeReceipt: vi.fn(),
}));

vi.mock('./cmrApi', () => api);

function renderPage() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter><CmrPage /></MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('CmrPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    useAuthStore.setState({
      accessToken: 'test-token',
      user: {
        username: 'test',
        displayName: 'Test',
        permissions: ['CMR_VIEW'],
        passwordChangeRequired: false,
      },
      initialized: true,
    });
  });

  it('keeps CMR workflows hidden while the backend feature flag is disabled', async () => {
    api.loadCmrStatus.mockResolvedValue({ enabled: false });

    renderPage();

    expect(await screen.findByText(/Custom milling is disabled/)).toBeInTheDocument();
    expect(screen.queryByText('Agreements and balances')).not.toBeInTheDocument();
    expect(api.loadCmrAgreements).not.toHaveBeenCalled();
  });

  it('shows isolated CMR stock ledgers and accrued charge records when enabled', async () => {
    api.loadCmrStatus.mockResolvedValue({ enabled: true });
    api.loadCmrLookups.mockResolvedValue({ varieties: [], warehouses: [], products: [], machines: [] });
    api.loadCmrAgreements.mockResolvedValue([{
      id: 1,
      agreementNumber: 'CMR-TEST-1',
      ownerName: 'Client One',
      ownerCode: 'CLIENT-1',
      ownerContact: null,
      targetOtrPercent: 65,
      millingChargePerQuintal: 100,
      active: true,
      paddyAvailableKg: 500,
      productAvailableKg: 20,
      chargesOutstanding: 12,
      entitlements: [],
    }]);
    api.loadCmrPaddyStock.mockResolvedValue([]);
    api.loadCmrPaddyLedger.mockResolvedValue([{
      id: 1,
      occurredAt: '2026-11-06T04:00:00Z',
      transactionType: 'PRODUCTION_ISSUE',
      agreementId: 1,
      agreementNumber: 'CMR-TEST-1',
      itemReference: 'CMR-LOT-1',
      itemName: 'IR64',
      warehouseName: 'Client Warehouse',
      quantityDeltaKg: -100,
      sourceReference: 'PRD/2026-27/0001',
    }]);
    api.loadCmrProductStock.mockResolvedValue([]);
    api.loadCmrProductLedger.mockResolvedValue([{
      id: 2,
      occurredAt: '2026-11-06T05:00:00Z',
      transactionType: 'PRODUCTION_OUTPUT',
      agreementId: 1,
      agreementNumber: 'CMR-TEST-1',
      itemReference: 'RICE-01',
      itemName: 'Raw Rice',
      warehouseName: 'Product Warehouse',
      quantityDeltaKg: 20,
      sourceReference: 'PRD/2026-27/0001',
    }]);
    api.loadCmrDeliveries.mockResolvedValue([]);
    api.loadCmrCharges.mockResolvedValue([{
      id: 1,
      agreementId: 1,
      agreementNumber: 'CMR-TEST-1',
      ownerName: 'Client One',
      productionBatchId: 1,
      batchNumber: 'PRD/2026-27/0001',
      chargeDate: '2026-11-06',
      inputQuantityKg: 100,
      ratePerQuintal: 100,
      amount: 100,
      settledAmount: 88,
      outstandingAmount: 12,
    }]);
    api.loadCmrChargeReceipts.mockResolvedValue([]);

    renderPage();

    expect(await screen.findByText('CMR-LOT-1')).toBeInTheDocument();
    expect(screen.getAllByText('PRODUCTION ISSUE')).toHaveLength(1);
    expect(screen.getByText('Raw Rice (RICE-01)')).toBeInTheDocument();
    expect(screen.getAllByText('PRD/2026-27/0001')).toHaveLength(3);
    expect(screen.getAllByText('₹12')).toHaveLength(2);
    expect(api.loadCmrPaddyLedger).toHaveBeenCalledOnce();
    expect(api.loadCmrProductLedger).toHaveBeenCalledOnce();
  });
});
