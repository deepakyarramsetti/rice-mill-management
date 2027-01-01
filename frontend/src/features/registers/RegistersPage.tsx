import { useEffect, useMemo, useState } from 'react';
import axios from 'axios';
import {
  Alert, Box, Button, Card, CardContent, CircularProgress, MenuItem, Stack, Table, TableBody,
  TableCell, TableContainer, TableHead, TablePagination, TableRow, TextField, Typography,
} from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useAuthStore } from '../auth/authStore';
import {
  downloadRegisterXlsx, loadAllRegisterRows, loadRegister, loadRegisterOptions,
  type RegisterFilters, type RegisterOption, type RegisterRow, type RegisterTotals, type RegisterType,
} from './registersApi';

const definitions: { type: RegisterType; label: string; permission: string | string[] }[] = [
  { type: 'purchases', label: 'Purchase', permission: 'PURCHASE_VIEW' },
  { type: 'sales', label: 'Sales', permission: 'SALES_VIEW' },
  { type: 'inward', label: 'Inward', permission: ['PURCHASE_VIEW', 'STOCK_VIEW'] },
  { type: 'outward', label: 'Outward', permission: 'DISPATCH_VIEW' },
  { type: 'stock', label: 'Stock', permission: 'STOCK_VIEW' },
];

const emptyFilters = (): RegisterFilters => ({
  fromDate: '', toDate: '', partyId: '', productId: '', warehouseId: '', page: 0, size: 50,
});

const formatNumber = (value: number | null | undefined) => value == null
  ? '—' : new Intl.NumberFormat('en-IN', { maximumFractionDigits: 4 }).format(value);
const formatMoney = (value: number | null | undefined) => value == null
  ? '—' : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 }).format(value);
const errorMessage = (error: unknown) => axios.isAxiosError<{ message?: string }>(error)
  ? error.response?.data?.message ?? error.message
  : error instanceof Error ? error.message : 'The register could not be loaded.';

function RegisterTable({ rows, type }: { rows: RegisterRow[]; type: RegisterType }) {
  const stock = type === 'stock';
  return (
    <TableContainer sx={{ overflowX: 'auto' }}>
      <Table size="small">
        <TableHead>
          <TableRow>
            {stock
              ? ['Product', 'Warehouse', 'Opening (kg)', 'Inward (kg)', 'Outward (kg)', 'Closing (kg)'].map((title) =>
                <TableCell key={title}>{title}</TableCell>)
              : ['Date', 'Document', 'Party', 'Product', 'Warehouse', 'Quantity', 'Amount', 'Status'].map((title) =>
                <TableCell key={title}>{title}</TableCell>)}
          </TableRow>
        </TableHead>
        <TableBody>
          {rows.map((row, index) => stock
            ? <TableRow key={`${row.documentNumber}-${index}`}>
              <TableCell>{row.productName ?? '—'}</TableCell>
              <TableCell>{row.warehouseName ?? '—'}</TableCell>
              <TableCell>{formatNumber(row.openingQuantity)}</TableCell>
              <TableCell>{formatNumber(row.inwardQuantity)}</TableCell>
              <TableCell>{formatNumber(row.outwardQuantity)}</TableCell>
              <TableCell>{formatNumber(row.closingQuantity)}</TableCell>
            </TableRow>
            : <TableRow key={`${row.documentNumber}-${index}`}>
              <TableCell>{row.date ?? '—'}</TableCell>
              <TableCell>{row.documentNumber ?? '—'}</TableCell>
              <TableCell>{row.partyName ?? '—'}</TableCell>
              <TableCell>{row.productName ?? '—'}</TableCell>
              <TableCell>{row.warehouseName ?? '—'}</TableCell>
              <TableCell>{formatNumber(row.quantity)} {row.unit ?? ''}</TableCell>
              <TableCell>{formatMoney(row.amount)}</TableCell>
              <TableCell>{row.invoiceStatus ?? row.status ?? '—'}</TableCell>
            </TableRow>)}
          {rows.length === 0 && <TableRow><TableCell colSpan={stock ? 6 : 8} align="center">
            No register rows match these filters.
          </TableCell></TableRow>}
        </TableBody>
      </Table>
    </TableContainer>
  );
}

function RegisterTotalsView({ totals, type }: { totals: RegisterTotals; type: RegisterType }) {
  if (type === 'stock') {
    return <Typography variant="body2">
      Filtered totals — Opening: {formatNumber(totals.openingQuantity)} kg + Inward: {formatNumber(totals.inwardQuantity)} kg
      {' '}− Outward: {formatNumber(totals.outwardQuantity)} kg = Closing: {formatNumber(totals.closingQuantity)} kg
    </Typography>;
  }
  return <Typography variant="body2">
    Filtered totals — Records: {totals.records}; Quantity: {formatNumber(totals.quantity)} kg;
    {' '}Sales/purchase value: {formatMoney(totals.amount)}
  </Typography>;
}

export default function RegistersPage() {
  const permissions = useAuthStore((state) => state.user?.permissions ?? []);
  const available = useMemo(() => definitions.filter(({ permission }) =>
    Array.isArray(permission) ? permission.some((item) => permissions.includes(item)) : permissions.includes(permission)),
  [permissions]);
  const [type, setType] = useState<RegisterType>(() => available[0]?.type ?? 'purchases');
  const [filters, setFilters] = useState<RegisterFilters>(emptyFilters);
  const [printRows, setPrintRows] = useState<{ items: RegisterRow[]; totals: RegisterTotals } | null>(null);
  const [actionError, setActionError] = useState('');
  const current = definitions.find((definition) => definition.type === type);
  const options = useQuery({
    queryKey: ['registers', 'options', type],
    queryFn: () => loadRegisterOptions(type),
    enabled: available.some((definition) => definition.type === type),
  });
  const result = useQuery({
    queryKey: ['registers', type, filters],
    queryFn: () => loadRegister(type, filters),
    enabled: available.some((definition) => definition.type === type),
  });

  useEffect(() => {
    if (!printRows) return;
    window.print();
    setPrintRows(null);
  }, [printRows]);

  const changeType = (next: RegisterType) => {
    setType(next);
    setFilters(emptyFilters());
  };
  const changeFilter = (name: keyof RegisterFilters, value: string) => {
    setFilters((previous) => ({ ...previous, [name]: value, page: 0 }));
  };
  const loadPrint = async () => {
    try {
      setActionError('');
      const data = await loadAllRegisterRows(type, filters);
      setPrintRows(data);
    } catch (error) {
      setActionError(errorMessage(error));
    }
  };
  const exportXlsx = async () => {
    try {
      setActionError('');
      const file = await downloadRegisterXlsx(type, filters);
      const url = URL.createObjectURL(file);
      const anchor = document.createElement('a');
      anchor.href = url;
      anchor.download = `${type}-register.xlsx`;
      document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();
      window.setTimeout(() => URL.revokeObjectURL(url), 0);
    } catch (error) {
      setActionError(errorMessage(error));
    }
  };
  const partyOptions: RegisterOption[] = options.data?.parties ?? [];
  const productOptions: RegisterOption[] = options.data?.products ?? [];
  const warehouseOptions: RegisterOption[] = options.data?.warehouses ?? [];
  const activeRows = result.data?.items ?? [];

  return (
    <>
      <Box id="register-screen">
        <Stack spacing={2.5}>
          <Box>
            <Typography variant="h4" fontWeight={750}>Registers</Typography>
            <Typography color="text.secondary">Search, review, and export filtered business registers.</Typography>
          </Box>
          {available.length === 0
            ? <Alert severity="error">You do not have permission to view registers.</Alert>
            : <>
              <Stack direction="row" spacing={1} useFlexGap flexWrap="wrap">
                {available.map((definition) => (
                  <Button key={definition.type} variant={type === definition.type ? 'contained' : 'outlined'}
                    onClick={() => changeType(definition.type)}>{definition.label}</Button>
                ))}
              </Stack>
              <Card><CardContent>
                <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} flexWrap="wrap">
                  <TextField label="From date" type="date" size="small" value={filters.fromDate}
                    onChange={(event) => changeFilter('fromDate', event.target.value)} InputLabelProps={{ shrink: true }} />
                  <TextField label="To date" type="date" size="small" value={filters.toDate}
                    onChange={(event) => changeFilter('toDate', event.target.value)} InputLabelProps={{ shrink: true }} />
                  {partyOptions.length > 0 && <TextField select label="Party" size="small" value={filters.partyId}
                    onChange={(event) => changeFilter('partyId', event.target.value)} sx={{ minWidth: 190 }}>
                    <MenuItem value="">All parties</MenuItem>
                    {partyOptions.map((option) => <MenuItem key={option.id} value={option.id}>{option.code} — {option.name}</MenuItem>)}
                  </TextField>}
                  {productOptions.length > 0 && <TextField select label={type === 'purchases' || type === 'inward' ? 'Variety' : 'Product'}
                    size="small" value={filters.productId} onChange={(event) => changeFilter('productId', event.target.value)}
                    sx={{ minWidth: 190 }}>
                    <MenuItem value="">All products</MenuItem>
                    {productOptions.map((option) => <MenuItem key={option.id} value={option.id}>{option.code} — {option.name}</MenuItem>)}
                  </TextField>}
                  {warehouseOptions.length > 0 && <TextField select label="Warehouse" size="small" value={filters.warehouseId}
                    onChange={(event) => changeFilter('warehouseId', event.target.value)} sx={{ minWidth: 190 }}>
                    <MenuItem value="">All warehouses</MenuItem>
                    {warehouseOptions.map((option) => <MenuItem key={option.id} value={option.id}>{option.code} — {option.name}</MenuItem>)}
                  </TextField>}
                </Stack>
              </CardContent></Card>
              {options.isError && <Alert severity="error">{errorMessage(options.error)}</Alert>}
              {result.isError && <Alert severity="error">{errorMessage(result.error)}</Alert>}
              {actionError && <Alert severity="error">{actionError}</Alert>}
              {result.isLoading
                ? <Box sx={{ display: 'grid', placeItems: 'center', minHeight: 160 }}><CircularProgress /></Box>
                : result.data && <Card><CardContent>
                  <Stack spacing={2}>
                    <Stack direction={{ xs: 'column', md: 'row' }} justifyContent="space-between" spacing={2}>
                      <Box>
                        <Typography variant="h6">{current?.label} register</Typography>
                        <RegisterTotalsView totals={result.data.totals} type={type} />
                      </Box>
                      <Stack direction="row" spacing={1}>
                        <Button variant="outlined" onClick={() => { void loadPrint(); }}>Print / Save PDF</Button>
                        <Button variant="contained" onClick={() => { void exportXlsx(); }}>Export Excel</Button>
                      </Stack>
                    </Stack>
                    <RegisterTable rows={activeRows} type={type} />
                    <TablePagination component="div" count={result.data.totalElements} page={filters.page}
                      rowsPerPage={filters.size} rowsPerPageOptions={[25, 50, 100, 200]}
                      onPageChange={(_event, page) => setFilters((previous) => ({ ...previous, page }))}
                      onRowsPerPageChange={(event) => setFilters((previous) => ({
                        ...previous, page: 0, size: Number(event.target.value),
                      }))} />
                  </Stack>
                </CardContent></Card>}
            </>}
        </Stack>
      </Box>
      {printRows && <Box id="register-print">
        <style>{'@media print { @page { size: landscape; margin: 12mm; } body * { visibility: hidden; } #register-print, #register-print * { visibility: visible; } #register-print { display: block !important; position: absolute; inset: 0; } #register-print .MuiTableContainer-root { overflow: visible !important; } #register-print thead { display: table-header-group; } #register-print tr { break-inside: avoid; page-break-inside: avoid; } }'}</style>
        <Typography variant="h5" fontWeight={700}>{current?.label} register</Typography>
        <Typography variant="body2" mb={2}>
          {filters.fromDate || 'All dates'} — {filters.toDate || 'Current'}
        </Typography>
        <RegisterTable rows={printRows.items} type={type} />
        <RegisterTotalsView totals={printRows.totals} type={type} />
      </Box>}
      <style>{'@media print { #register-screen { display: none !important; } #register-print { display: block !important; } } #register-print { display: none; }'}</style>
    </>
  );
}
