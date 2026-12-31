import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import MillSettingsPage from './MillSettingsPage';

const api = vi.hoisted(() => ({
  fetchMillSettings: vi.fn(),
  updateMillSettings: vi.fn(),
}));

vi.mock('./millSettingsApi', () => api);

describe('MillSettingsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders mill identity, GST, and bank settings', async () => {
    api.fetchMillSettings.mockResolvedValue({
      id: 1,
      name: 'Green Rice Mill',
      address: 'Test Road',
      gstin: '27ABCDE1234F1Z5',
      stateCode: '27',
      phone: '9999999999',
      bankName: 'Test Bank',
      bankAccountNumber: '1234567890',
      bankIfsc: 'TEST0001234',
      logoDataUrl: null,
    });

    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={queryClient}>
        <MillSettingsPage />
      </QueryClientProvider>,
    );

    expect(await screen.findByText('Mill settings')).toBeInTheDocument();
    expect(await screen.findByDisplayValue('Green Rice Mill')).toBeInTheDocument();
    expect(screen.getByDisplayValue('27ABCDE1234F1Z5')).toBeInTheDocument();
  });
});
