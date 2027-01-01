import { lazy, Suspense, useEffect, useState } from 'react';
import { createBrowserRouter, Navigate, Outlet, useLocation } from 'react-router-dom';
import { Alert, Box, CircularProgress } from '@mui/material';
import { useAuthStore } from '../features/auth/authStore';
import { AppShell } from '../layout/AppShell';
import { loadCurrentUser, refreshAccessToken } from '../features/auth/authApi';

const LoginPage = lazy(() => import('../features/auth/LoginPage'));
const DashboardPage = lazy(() => import('../features/dashboard/DashboardPage'));
const RolesPage = lazy(() => import('../features/admin/RolesPage'));
const UsersPage = lazy(() => import('../features/admin/UsersPage'));
const MillSettingsPage = lazy(() => import('../features/admin/MillSettingsPage'));
const MastersPage = lazy(() => import('../features/masters/MastersPage'));
const ChangePasswordPage = lazy(() => import('../features/auth/ChangePasswordPage'));
const PurchasesPage = lazy(() => import('../features/purchases/PurchasesPage'));
const ProductionPage = lazy(() => import('../features/production/ProductionPage'));
const InventoryPage = lazy(() => import('../features/inventory/InventoryPage'));
const SalesPage = lazy(() => import('../features/sales/SalesPage'));
const SalesInvoicePrintPage = lazy(() => import('../features/sales/SalesInvoicePrintPage'));
const FinancePage = lazy(() => import('../features/finance/FinancePage'));
const CmrPage = lazy(() => import('../features/cmr/CmrPage'));
const RegistersPage = lazy(() => import('../features/registers/RegistersPage'));

function RequirePermission({ permission, children }: { permission: string | string[]; children: React.ReactNode }) {
  const allowed = useAuthStore((state) => {
    const permissions = state.user?.permissions ?? [];
    return Array.isArray(permission) ? permission.some((item) => permissions.includes(item)) : permissions.includes(permission);
  });
  if (!allowed) return <Alert severity="error" sx={{ mt: 3 }}>You do not have permission to access this page.</Alert>;
  return <Suspense fallback={<PageFallback />}>{children}</Suspense>;
}

function ProtectedLayout() {
  const accessToken = useAuthStore((state) => state.accessToken);
  const initialized = useAuthStore((state) => state.initialized);
  const passwordChangeRequired = useAuthStore((state) => state.user?.passwordChangeRequired ?? false);
  const location = useLocation();
  if (!initialized) return <PageFallback />;
  if (!accessToken) return <Navigate to="/login" replace />;
  if (passwordChangeRequired && location.pathname !== '/change-password') return <Navigate to="/change-password" replace />;
  if (!passwordChangeRequired && location.pathname === '/change-password') return <Navigate to="/dashboard" replace />;
  if (passwordChangeRequired) return <Outlet />;
  return <AppShell><Outlet /></AppShell>;
}

function AuthBootstrap({ children }: { children: React.ReactNode }) {
  const [ready, setReady] = useState(false);
  const setInitialized = useAuthStore((state) => state.setInitialized);
  useEffect(() => {
    void refreshAccessToken()
      .then(async (token) => {
        const user = await loadCurrentUser();
        useAuthStore.getState().setSession(token, user);
      })
      .catch(() => {
        useAuthStore.getState().clear();
      })
      .finally(() => {
        setInitialized();
        setReady(true);
      });
  }, [setInitialized]);
  return ready ? children : <PageFallback />;
}

function PageFallback() {
  return <Box sx={{ minHeight: '50vh', display: 'grid', placeItems: 'center' }}><CircularProgress aria-label="Loading page" /></Box>;
}

export const router = createBrowserRouter([
  {
    path: '/login',
    element: <Suspense fallback={<PageFallback />}><LoginPage /></Suspense>,
  },
  {
    path: '/',
    element: <ProtectedLayout />,
    children: [
      { index: true, element: <Navigate to="/dashboard" replace /> },
      { path: 'dashboard', element: <Suspense fallback={<PageFallback />}><DashboardPage /></Suspense> },
      { path: 'admin/roles', element: <RequirePermission permission="USER_MANAGE"><RolesPage /></RequirePermission> },
      { path: 'admin/users', element: <RequirePermission permission="USER_MANAGE"><UsersPage /></RequirePermission> },
      { path: 'admin/mill-settings', element: <RequirePermission permission="USER_MANAGE"><MillSettingsPage /></RequirePermission> },
      { path: 'masters', element: <RequirePermission permission="MASTER_DATA_VIEW"><MastersPage /></RequirePermission> },
      { path: 'purchases', element: <RequirePermission permission="PURCHASE_VIEW"><PurchasesPage /></RequirePermission> },
      { path: 'production', element: <RequirePermission permission="PRODUCTION_VIEW"><ProductionPage /></RequirePermission> },
      { path: 'cmr', element: <RequirePermission permission="CMR_VIEW"><CmrPage /></RequirePermission> },
      { path: 'inventory', element: <RequirePermission permission="STOCK_VIEW"><InventoryPage /></RequirePermission> },
      { path: 'sales', element: <RequirePermission permission="SALES_VIEW"><SalesPage /></RequirePermission> },
      { path: 'sales/invoices/:id/print', element: <RequirePermission permission="SALES_VIEW"><SalesInvoicePrintPage /></RequirePermission> },
      { path: 'registers', element: <RequirePermission permission={[
        'PURCHASE_VIEW', 'SALES_VIEW', 'STOCK_VIEW', 'DISPATCH_VIEW',
      ]}><RegistersPage /></RequirePermission> },
      { path: 'finance', element: <RequirePermission permission={[
        'SUPPLIER_PAYMENT_RECORD', 'BROKER_PAYMENT_RECORD', 'CUSTOMER_RECEIPT_RECORD', 'EXPENSE_MANAGE',
        'REPORT_VIEW_FINANCIAL',
      ]}><FinancePage /></RequirePermission> },
      { path: 'change-password', element: <Suspense fallback={<PageFallback />}><ChangePasswordPage /></Suspense> },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
]);

export { AuthBootstrap };
