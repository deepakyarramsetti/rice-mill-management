import { useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  AppBar, Avatar, Box, Divider, Drawer, IconButton, List, ListItemButton, ListItemIcon, ListItemText,
  Menu, MenuItem, Snackbar, Toolbar, Tooltip, Typography, useMediaQuery, Alert,
} from '@mui/material';
import DashboardRounded from '@mui/icons-material/DashboardRounded';
import MenuRounded from '@mui/icons-material/MenuRounded';
import NotificationsNoneRounded from '@mui/icons-material/NotificationsNoneRounded';
import RiceBowlRounded from '@mui/icons-material/RiceBowlRounded';
import SecurityRounded from '@mui/icons-material/SecurityRounded';
import Inventory2Rounded from '@mui/icons-material/Inventory2Rounded';
import LocalShippingRounded from '@mui/icons-material/LocalShippingRounded';
import PrecisionManufacturingRounded from '@mui/icons-material/PrecisionManufacturingRounded';
import PointOfSaleRounded from '@mui/icons-material/PointOfSaleRounded';
import AccountBalanceWalletRounded from '@mui/icons-material/AccountBalanceWalletRounded';
import SettingsRounded from '@mui/icons-material/SettingsRounded';
import AssessmentRounded from '@mui/icons-material/AssessmentRounded';
import { useTheme } from '@mui/material/styles';
import { logout } from '../features/auth/authApi';
import { useAuthStore, usePermission } from '../features/auth/authStore';

const drawerWidth = 248;

export function AppShell({ children }: { children: React.ReactNode }) {
  const [mobileOpen, setMobileOpen] = useState(false);
  const [profileAnchor, setProfileAnchor] = useState<HTMLElement | null>(null);
  const [notificationAnchor, setNotificationAnchor] = useState<HTMLElement | null>(null);
  const [logoutError, setLogoutError] = useState(false);
  const theme = useTheme();
  const isMobile = useMediaQuery(theme.breakpoints.down('md'));
  const navigate = useNavigate();
  const user = useAuthStore((state) => state.user);
  const clear = useAuthStore((state) => state.clear);
  const canManageUsers = usePermission('USER_MANAGE');
  const canViewMasters = usePermission('MASTER_DATA_VIEW');
  const canViewPurchases = usePermission('PURCHASE_VIEW');
  const canViewProduction = usePermission('PRODUCTION_VIEW');
  const canViewCmr = usePermission('CMR_VIEW');
  const canViewInventory = usePermission('STOCK_VIEW');
  const canViewSales = usePermission('SALES_VIEW');
  const canViewDispatches = usePermission('DISPATCH_VIEW');
  const canViewRegisters = canViewPurchases || canViewSales || canViewInventory || canViewDispatches;
  const canViewFinance = usePermission('SUPPLIER_PAYMENT_RECORD')
    || usePermission('BROKER_PAYMENT_RECORD')
    || usePermission('CUSTOMER_RECEIPT_RECORD')
    || usePermission('EXPENSE_MANAGE')
    || usePermission('REPORT_VIEW_FINANCIAL');

  const handleLogout = async () => {
    try {
      await logout();
      clear();
      navigate('/login', { replace: true });
    } catch {
      setLogoutError(true);
    }
  };

  const drawer = (
    <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column', bgcolor: '#143F2A', color: '#fff' }}>
      <Box sx={{ px: 2.5, py: 2.25, display: 'flex', alignItems: 'center', gap: 1.5 }}>
        <Avatar sx={{ bgcolor: '#C9A24B', color: '#173A27', width: 40, height: 40 }}><RiceBowlRounded /></Avatar>
        <Box>
          <Typography fontWeight={750} lineHeight={1.2}>Rice Mill ERP</Typography>
          <Typography variant="caption" sx={{ color: 'rgba(255,255,255,.65)' }}>Operations platform</Typography>
        </Box>
      </Box>
      <Divider sx={{ borderColor: 'rgba(255,255,255,.13)' }} />
      <Typography variant="overline" sx={{ px: 2.5, pt: 2, color: 'rgba(255,255,255,.56)', letterSpacing: '.12em' }}>
        WORKSPACE
      </Typography>
      <List sx={{ px: 1.25, pt: 0.5 }}>
        <ListItemButton component={NavLink} to="/dashboard" onClick={() => setMobileOpen(false)}
          sx={{ borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
          <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><DashboardRounded /></ListItemIcon>
          <ListItemText primary="Dashboard" primaryTypographyProps={{ fontWeight: 650 }} />
        </ListItemButton>
        {canManageUsers && (
          <>
            <ListItemButton component={NavLink} to="/admin/users" onClick={() => setMobileOpen(false)}
              sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
              <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><SecurityRounded /></ListItemIcon>
              <ListItemText primary="User management" primaryTypographyProps={{ fontWeight: 650 }} />
            </ListItemButton>
            <ListItemButton component={NavLink} to="/admin/roles" onClick={() => setMobileOpen(false)}
              sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
              <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><SecurityRounded /></ListItemIcon>
              <ListItemText primary="Role permissions" primaryTypographyProps={{ fontWeight: 650 }} />
            </ListItemButton>
            <ListItemButton component={NavLink} to="/admin/mill-settings" onClick={() => setMobileOpen(false)}
              sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
              <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><SettingsRounded /></ListItemIcon>
              <ListItemText primary="Mill settings" primaryTypographyProps={{ fontWeight: 650 }} />
            </ListItemButton>
          </>
        )}
        {canViewMasters && (
          <ListItemButton component={NavLink} to="/masters" onClick={() => setMobileOpen(false)}
            sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
            <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><Inventory2Rounded /></ListItemIcon>
            <ListItemText primary="Master data" primaryTypographyProps={{ fontWeight: 650 }} />
          </ListItemButton>
        )}
        {canViewPurchases && (
          <ListItemButton component={NavLink} to="/purchases" onClick={() => setMobileOpen(false)}
            sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
            <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><LocalShippingRounded /></ListItemIcon>
            <ListItemText primary="Purchases & weighbridge" primaryTypographyProps={{ fontWeight: 650 }} />
          </ListItemButton>
        )}
        {canViewProduction && (
          <ListItemButton component={NavLink} to="/production" onClick={() => setMobileOpen(false)}
            sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
            <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><PrecisionManufacturingRounded /></ListItemIcon>
            <ListItemText primary="Production" primaryTypographyProps={{ fontWeight: 650 }} />
          </ListItemButton>
        )}
        {canViewCmr && (
          <ListItemButton component={NavLink} to="/cmr" onClick={() => setMobileOpen(false)}
            sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
            <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><RiceBowlRounded /></ListItemIcon>
            <ListItemText primary="Custom milling" primaryTypographyProps={{ fontWeight: 650 }} />
          </ListItemButton>
        )}
        {canViewInventory && (
          <ListItemButton component={NavLink} to="/inventory" onClick={() => setMobileOpen(false)}
            sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
            <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><Inventory2Rounded /></ListItemIcon>
            <ListItemText primary="Inventory" primaryTypographyProps={{ fontWeight: 650 }} />
          </ListItemButton>
        )}
        {canViewSales && (
          <ListItemButton component={NavLink} to="/sales" onClick={() => setMobileOpen(false)}
            sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
            <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><PointOfSaleRounded /></ListItemIcon>
            <ListItemText primary="Sales & dispatch" primaryTypographyProps={{ fontWeight: 650 }} />
          </ListItemButton>
        )}
        {canViewFinance && (
          <ListItemButton component={NavLink} to="/finance" onClick={() => setMobileOpen(false)}
            sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
            <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><AccountBalanceWalletRounded /></ListItemIcon>
            <ListItemText primary="Payments & finance" primaryTypographyProps={{ fontWeight: 650 }} />
          </ListItemButton>
        )}
        {canViewRegisters && (
          <ListItemButton component={NavLink} to="/registers" onClick={() => setMobileOpen(false)}
            sx={{ mt: 0.5, borderRadius: 2, color: '#fff', '&.active': { bgcolor: 'rgba(255,255,255,.12)' }, '&:hover': { bgcolor: 'rgba(255,255,255,.1)' } }}>
            <ListItemIcon sx={{ color: '#D5B66F', minWidth: 40 }}><AssessmentRounded /></ListItemIcon>
            <ListItemText primary="Registers" primaryTypographyProps={{ fontWeight: 650 }} />
          </ListItemButton>
        )}
      </List>
      <Box sx={{ mt: 'auto', p: 2 }}>
        <Box sx={{ p: 1.5, border: '1px solid rgba(255,255,255,.14)', borderRadius: 2 }}>
          <Typography variant="caption" display="block" sx={{ color: 'rgba(255,255,255,.6)' }}>CURRENT MILL</Typography>
          <Typography variant="body2" fontWeight={650}>Single mill workspace</Typography>
        </Box>
      </Box>
    </Box>
  );

  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', bgcolor: 'background.default' }}>
      <AppBar position="fixed" elevation={0} sx={{
        width: { md: `calc(100% - ${drawerWidth}px)` }, ml: { md: `${drawerWidth}px` },
        bgcolor: 'rgba(255,255,255,.94)', color: 'text.primary', borderBottom: '1px solid #E8EBE6', backdropFilter: 'blur(10px)',
      }}>
        <Toolbar sx={{ minHeight: '72px !important', gap: 1 }}>
          {isMobile && <IconButton aria-label="Open navigation" onClick={() => setMobileOpen(true)}><MenuRounded /></IconButton>}
          <Box sx={{ flex: 1 }}>
            <Typography variant="caption" color="text.secondary">Rice Mill ERP / Workspace</Typography>
            <Typography variant="subtitle1" fontWeight={700}>Mill operations</Typography>
          </Box>
          <Tooltip title="Notifications">
            <IconButton aria-label="Notifications" onClick={(event) => setNotificationAnchor(event.currentTarget)}>
              <NotificationsNoneRounded />
            </IconButton>
          </Tooltip>
          <Menu anchorEl={notificationAnchor} open={Boolean(notificationAnchor)} onClose={() => setNotificationAnchor(null)}>
            <Box role="status" sx={{ px: 2, py: 1.5, maxWidth: 280 }}>
              <Typography variant="body2" fontWeight={650}>No notifications yet</Typography>
              <Typography variant="caption" color="text.secondary">
                Operational alerts will appear here as mill modules are enabled.
              </Typography>
            </Box>
          </Menu>
          <IconButton aria-label="Open profile menu" onClick={(event) => setProfileAnchor(event.currentTarget)}>
            <Avatar sx={{ width: 34, height: 34, bgcolor: 'primary.main', fontSize: 14 }}>{user?.displayName.slice(0, 1) ?? 'U'}</Avatar>
          </IconButton>
          <Menu anchorEl={profileAnchor} open={Boolean(profileAnchor)} onClose={() => setProfileAnchor(null)}>
            <MenuItem disabled>{user?.displayName ?? 'Signed in user'}</MenuItem>
            <MenuItem onClick={() => { setProfileAnchor(null); void handleLogout(); }}>Sign out</MenuItem>
          </Menu>
        </Toolbar>
      </AppBar>
      <Box component="nav" sx={{ width: { md: drawerWidth }, flexShrink: { md: 0 } }}>
        <Drawer variant="temporary" open={mobileOpen} onClose={() => setMobileOpen(false)}
          ModalProps={{ keepMounted: true }} sx={{ display: { xs: 'block', md: 'none' }, '& .MuiDrawer-paper': { width: drawerWidth, border: 0 } }}>
          {drawer}
        </Drawer>
        <Drawer variant="permanent" open sx={{ display: { xs: 'none', md: 'block' }, '& .MuiDrawer-paper': { width: drawerWidth, border: 0 } }}>
          {drawer}
        </Drawer>
      </Box>
      <Box component="main" sx={{ flexGrow: 1, minWidth: 0, px: { xs: 2, sm: 3, lg: 4 }, pb: 5 }}>
        <Toolbar sx={{ minHeight: '72px !important' }} />
        {children}
      </Box>
      <Snackbar open={logoutError} autoHideDuration={7000} onClose={() => setLogoutError(false)}>
        <Alert severity="error" onClose={() => setLogoutError(false)}>
          The server could not revoke this session. Check the connection and try signing out again.
        </Alert>
      </Snackbar>
    </Box>
  );
}
