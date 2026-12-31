import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import UsersPage from './UsersPage';

const api = vi.hoisted(() => ({
  fetchAdminUsers: vi.fn(),
  fetchRoles: vi.fn(),
  createAdminUser: vi.fn(),
  updateAdminUser: vi.fn(),
  deactivateAdminUser: vi.fn(),
  resetAdminUserPassword: vi.fn(),
}));

vi.mock('./usersApi', () => api);

describe('UsersPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders users and available roles', async () => {
    api.fetchAdminUsers.mockResolvedValue([{
      id: 1,
      username: 'admin',
      displayName: 'Administrator',
      active: true,
      passwordChangeRequired: false,
      roleCodes: ['ADMIN'],
    }]);
    api.fetchRoles.mockResolvedValue([{ id: 1, code: 'ADMIN', name: 'Admin' }]);

    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter><UsersPage /></MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('User management')).toBeInTheDocument();
    expect(screen.getByText('Administrator')).toBeInTheDocument();
    expect(screen.getByText('Deactivate')).toBeInTheDocument();
  });
});
