import { createTheme } from '@mui/material/styles';

export const theme = createTheme({
  palette: {
    mode: 'light',
    primary: { main: '#1F5C3A', dark: '#15452B', contrastText: '#FFFFFF' },
    secondary: { main: '#C9A24B', contrastText: '#1E2622' },
    background: { default: '#F7F6F2', paper: '#FFFFFF' },
    text: { primary: '#1E2622', secondary: '#68756E' },
    success: { main: '#2E7D52' },
    warning: { main: '#9A6500' },
    error: { main: '#B3261E' },
    info: { main: '#256D85' },
  },
  typography: {
    fontFamily: 'Inter, "Segoe UI", Arial, sans-serif',
    h1: { fontSize: '2rem', fontWeight: 700, letterSpacing: '-0.035em' },
    h2: { fontSize: '1.5rem', fontWeight: 700, letterSpacing: '-0.025em' },
    h3: { fontSize: '1.15rem', fontWeight: 650 },
    body1: { fontSize: '0.95rem' },
    body2: { fontSize: '0.875rem' },
    caption: { fontSize: '0.75rem' },
  },
  shape: { borderRadius: 12 },
  spacing: 8,
  components: {
    MuiButton: {
      styleOverrides: {
        root: { minHeight: 42, borderRadius: 9, textTransform: 'none', fontWeight: 650 },
      },
    },
    MuiTextField: { defaultProps: { size: 'small', fullWidth: true } },
    MuiPaper: { styleOverrides: { rounded: { borderRadius: 12 } } },
    MuiCard: { styleOverrides: { root: { border: '1px solid #E8EBE6', boxShadow: '0 8px 26px rgb(25 48 35 / 6%)' } } },
  },
});
