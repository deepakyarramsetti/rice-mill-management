import { useMemo, useState } from 'react';
import axios from 'axios';
import {
  Alert, Box, Button, Card, CardContent, CircularProgress, MenuItem, Stack, Table, TableBody,
  TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { usePermission } from '../auth/authStore';
import {
  adjustInventory, loadInventoryBalances, loadInventoryLedger, loadInventoryLookups,
  loadInventoryReconciliation, transferInventory,
  type InventoryStockRow, type InventoryType,
} from './inventoryApi';

const now = new Date();
const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
const typeOptions: { value: InventoryType; label: string }[] = [
  { value: 'PADDY', label: 'Paddy lot' },
  { value: 'PRODUCT', label: 'Product (rice/byproduct)' },
  { value: 'PACKAGING', label: 'Packaging' },
];

const paddyOptionKey = (lot: { lotId: number; warehouseId: number }) => `${lot.lotId}:${lot.warehouseId}`;

function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message ?? error.message;
  }
  return error instanceof Error ? error.message : 'The inventory request failed.';
}

function formatQuantity(value: number, unit: string): string {
  return `${new Intl.NumberFormat('en-IN', { maximumFractionDigits: 4 }).format(value)} ${unit}`;
}

export default function InventoryPage() {
  const queryClient = useQueryClient();
  const canTransfer = usePermission('STOCK_TRANSFER');
  const canAdjust = usePermission('STOCK_ADJUST');
  const [inventoryTypeFilter, setInventoryTypeFilter] = useState('');
  const [warehouseFilter, setWarehouseFilter] = useState('');
  const [search, setSearch] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [transferType, setTransferType] = useState<InventoryType>('PRODUCT');
  const [transferItemId, setTransferItemId] = useState('');
  const [transferLotId, setTransferLotId] = useState('');
  const [sourceWarehouseId, setSourceWarehouseId] = useState('');
  const [destinationWarehouseId, setDestinationWarehouseId] = useState('');
  const [transferQuantity, setTransferQuantity] = useState('');
  const [transferReason, setTransferReason] = useState('');
  const [adjustmentType, setAdjustmentType] = useState<InventoryType>('PRODUCT');
  const [adjustmentItemId, setAdjustmentItemId] = useState('');
  const [adjustmentLotId, setAdjustmentLotId] = useState('');
  const [adjustmentWarehouseId, setAdjustmentWarehouseId] = useState('');
  const [countedQuantity, setCountedQuantity] = useState('');
  const [adjustmentUnitCost, setAdjustmentUnitCost] = useState('');
  const [adjustmentReason, setAdjustmentReason] = useState('');

  const lookups = useQuery({ queryKey: ['inventory', 'lookups'], queryFn: loadInventoryLookups });
  const balanceFilters = {
    inventoryType: inventoryTypeFilter ? inventoryTypeFilter as InventoryType : undefined,
    warehouseId: warehouseFilter ? Number(warehouseFilter) : undefined,
    search,
  };
  const balances = useQuery({
    queryKey: ['inventory', 'balances', balanceFilters],
    queryFn: () => loadInventoryBalances(balanceFilters),
  });
  const reconciliation = useQuery({
    queryKey: ['inventory', 'reconciliation', balanceFilters.inventoryType, balanceFilters.warehouseId],
    queryFn: () => loadInventoryReconciliation({
      inventoryType: balanceFilters.inventoryType,
      warehouseId: balanceFilters.warehouseId,
    }),
  });
  const ledgerFilters = {
    inventoryType: balanceFilters.inventoryType,
    warehouseId: balanceFilters.warehouseId,
    fromDate: fromDate || undefined,
    toDate: toDate || undefined,
  };
  const ledger = useQuery({
    queryKey: ['inventory', 'ledger', ledgerFilters],
    queryFn: () => loadInventoryLedger(ledgerFilters),
  });
  const invalidateInventory = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['inventory', 'balances'] }),
      queryClient.invalidateQueries({ queryKey: ['inventory', 'ledger'] }),
      queryClient.invalidateQueries({ queryKey: ['inventory', 'reconciliation'] }),
      queryClient.invalidateQueries({ queryKey: ['inventory', 'lookups'] }),
    ]);
  };
  const transferMutation = useMutation({
    mutationFn: transferInventory,
    onSuccess: async (result) => {
      setSuccessMessage(`Transfer ${result.movementNumber} posted successfully.`);
      setTransferQuantity('');
      setTransferReason('');
      await invalidateInventory();
    },
  });
  const adjustmentMutation = useMutation({
    mutationFn: adjustInventory,
    onSuccess: async (result) => {
      setSuccessMessage(`Adjustment ${result.movementNumber} posted. New balance: ${
        formatQuantity(result.destinationBalance, result.inventoryType === 'PACKAGING' ? 'pieces' : 'kg')
      }.`);
      setCountedQuantity('');
      setAdjustmentUnitCost('');
      setAdjustmentReason('');
      await invalidateInventory();
    },
  });
  const warehouses = lookups.data?.warehouses ?? [];
  const transferItems = useMemo(() => {
    if (transferType === 'PRODUCT') return lookups.data?.products ?? [];
    if (transferType === 'PACKAGING') return lookups.data?.packaging ?? [];
    return [];
  }, [lookups.data, transferType]);
  const adjustmentItems = useMemo(() => {
    if (adjustmentType === 'PRODUCT') return lookups.data?.products ?? [];
    if (adjustmentType === 'PACKAGING') return lookups.data?.packaging ?? [];
    return [];
  }, [lookups.data, adjustmentType]);
  const selectedTransferLot = lookups.data?.paddyLots.find((lot) => paddyOptionKey(lot) === transferLotId);
  const selectedAdjustmentLot = lookups.data?.paddyLots.find((lot) => paddyOptionKey(lot) === adjustmentLotId);
  const anyError = lookups.isError || balances.isError || ledger.isError || reconciliation.isError
    || transferMutation.isError || adjustmentMutation.isError;
  const activeError = lookups.error ?? balances.error ?? ledger.error ?? reconciliation.error
    ?? transferMutation.error ?? adjustmentMutation.error;

  const selectRowForTransfer = (row: InventoryStockRow) => {
    setTransferType(row.inventoryType);
    setTransferItemId(String(row.itemId));
    setTransferLotId(row.lotId ? paddyOptionKey({ lotId: row.lotId, warehouseId: row.warehouseId }) : '');
    setSourceWarehouseId(String(row.warehouseId));
    setTransferQuantity('');
    setTransferReason('');
  };

  const selectRowForAdjustment = (row: InventoryStockRow) => {
    setAdjustmentType(row.inventoryType);
    setAdjustmentItemId(String(row.itemId));
    setAdjustmentLotId(row.lotId ? paddyOptionKey({ lotId: row.lotId, warehouseId: row.warehouseId }) : '');
    setAdjustmentWarehouseId(String(row.warehouseId));
    setCountedQuantity('');
    setAdjustmentUnitCost('');
    setAdjustmentReason('');
  };

  const submitTransfer = () => {
    const quantity = Number(transferQuantity);
    if (!transferItemId || !sourceWarehouseId || !destinationWarehouseId || !transferReason.trim()
      || !Number.isFinite(quantity) || quantity <= 0
      || (transferType === 'PACKAGING' && !Number.isInteger(quantity))
      || (transferType === 'PADDY' && !selectedTransferLot)) return;
    transferMutation.mutate({
      inventoryType: transferType,
      itemId: transferType === 'PADDY' ? selectedTransferLot?.itemId ?? 0 : Number(transferItemId),
      lotId: transferType === 'PADDY' ? selectedTransferLot?.lotId ?? null : null,
      sourceWarehouseId: Number(sourceWarehouseId),
      destinationWarehouseId: Number(destinationWarehouseId),
      quantityKg: transferType === 'PACKAGING' ? null : quantity,
      quantityPieces: transferType === 'PACKAGING' ? quantity : null,
      effectiveDate: today,
      reason: transferReason.trim(),
    });
  };

  const submitAdjustment = () => {
    const quantity = Number(countedQuantity);
    if (!adjustmentItemId || !adjustmentWarehouseId || !adjustmentReason.trim()
      || countedQuantity === '' || !Number.isFinite(quantity) || quantity < 0
      || (adjustmentType === 'PADDY' && !selectedAdjustmentLot)
      || (adjustmentType === 'PACKAGING' && !Number.isInteger(quantity))) return;
    adjustmentMutation.mutate({
      inventoryType: adjustmentType,
      itemId: adjustmentType === 'PADDY' ? selectedAdjustmentLot?.itemId ?? 0 : Number(adjustmentItemId),
      lotId: adjustmentType === 'PADDY' ? selectedAdjustmentLot?.lotId ?? null : null,
      warehouseId: Number(adjustmentWarehouseId),
      countedQuantityKg: adjustmentType === 'PACKAGING' ? null : quantity,
      countedPieces: adjustmentType === 'PACKAGING' ? quantity : null,
      unitCostPerKg: adjustmentType === 'PRODUCT' && adjustmentUnitCost !== ''
        ? Number(adjustmentUnitCost) : null,
      effectiveDate: today,
      reason: adjustmentReason.trim(),
    });
  };

  const chooseTransferLot = (lotId: string) => {
    setTransferLotId(lotId);
    const lot = lookups.data?.paddyLots.find((option) => paddyOptionKey(option) === lotId);
    setTransferItemId(lot ? String(lot.itemId) : '');
    if (lot) setSourceWarehouseId(String(lot.warehouseId));
  };

  const chooseAdjustmentLot = (lotId: string) => {
    setAdjustmentLotId(lotId);
    const lot = lookups.data?.paddyLots.find((option) => paddyOptionKey(option) === lotId);
    setAdjustmentItemId(lot ? String(lot.itemId) : '');
    if (lot) setAdjustmentWarehouseId(String(lot.warehouseId));
  };

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box>
        <Typography variant="h1">Inventory</Typography>
        <Typography color="text.secondary" sx={{ mt: 0.75 }}>
          Review paddy, finished product, and packaging balances; post controlled movements and reconcile ledgers.
        </Typography>
      </Box>
      {anyError && <Alert severity="error">{getErrorMessage(activeError)}</Alert>}
      {successMessage && <Alert severity="success" onClose={() => setSuccessMessage('')}>{successMessage}</Alert>}
      {(lookups.isLoading || balances.isLoading) && <CircularProgress aria-label="Loading inventory data" />}

      <Card>
        <CardContent>
          <Typography variant="h3" sx={{ mb: 2 }}>Stock balances</Typography>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ mb: 2 }}>
            <TextField select label="Inventory type" value={inventoryTypeFilter} onChange={(event) => setInventoryTypeFilter(event.target.value)} sx={{ minWidth: 210 }}>
              <MenuItem value="">All inventory</MenuItem>
              {typeOptions.map((option) => <MenuItem key={option.value} value={option.value}>{option.label}</MenuItem>)}
            </TextField>
            <TextField select label="Warehouse" value={warehouseFilter} onChange={(event) => setWarehouseFilter(event.target.value)} sx={{ minWidth: 210 }}>
              <MenuItem value="">All warehouses</MenuItem>
              {warehouses.map((warehouse) => <MenuItem key={warehouse.id} value={warehouse.id}>{warehouse.name}</MenuItem>)}
            </TextField>
            <TextField label="Search code, item, lot, warehouse" value={search} onChange={(event) => setSearch(event.target.value)} />
          </Stack>
          <Box sx={{ overflowX: 'auto' }}>
            <Table size="small">
              <TableHead><TableRow>
                <TableCell>Type</TableCell><TableCell>Item / lot</TableCell><TableCell>Warehouse</TableCell>
                <TableCell align="right">Balance</TableCell><TableCell align="right">Cost / kg</TableCell>
                <TableCell align="right">Stock value</TableCell><TableCell>Actions</TableCell>
              </TableRow></TableHead>
              <TableBody>
                {(balances.data ?? []).map((row) => (
                  <TableRow key={`${row.inventoryType}-${row.itemId}-${row.lotId ?? ''}-${row.warehouseId}`}>
                    <TableCell>{row.inventoryType}</TableCell>
                    <TableCell>{row.itemCode} · {row.itemName}{row.lotNumber ? ` · ${row.lotNumber}` : ''}</TableCell>
                    <TableCell>{row.warehouseName}</TableCell>
                    <TableCell align="right">{formatQuantity(row.quantity, row.unit)}</TableCell>
                    <TableCell align="right">{row.unit === 'kg' ? `₹${row.unitCostPerKg.toFixed(4)}` : '—'}</TableCell>
                    <TableCell align="right">{row.unit === 'kg' ? `₹${row.stockValue.toFixed(2)}` : '—'}</TableCell>
                    <TableCell>
                      <Stack direction="row" spacing={1}>
                        {canTransfer && <Button size="small" disabled={row.quantity <= 0} onClick={() => selectRowForTransfer(row)}>Transfer</Button>}
                        {canAdjust && <Button size="small" onClick={() => selectRowForAdjustment(row)}>Count / adjust</Button>}
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))}
                {!balances.isLoading && (balances.data?.length ?? 0) === 0 && (
                  <TableRow><TableCell colSpan={7}>No stock balances match these filters.</TableCell></TableRow>
                )}
              </TableBody>
            </Table>
          </Box>
        </CardContent>
      </Card>

      {(canTransfer || canAdjust) && (
        <Stack direction={{ xs: 'column', xl: 'row' }} spacing={3} alignItems="stretch">
          {canTransfer && (
            <Card sx={{ flex: 1 }}>
              <CardContent>
                <Typography variant="h3" sx={{ mb: 2 }}>Warehouse transfer</Typography>
                <Stack spacing={2}>
                  <TextField select label="Inventory type" value={transferType} onChange={(event) => {
                    setTransferType(event.target.value as InventoryType);
                    setTransferItemId(''); setTransferLotId('');
                  }}>
                    {typeOptions.map((option) => <MenuItem key={option.value} value={option.value}>{option.label}</MenuItem>)}
                  </TextField>
                  {transferType === 'PADDY' ? (
                    <TextField select label="Paddy lot and source" value={transferLotId} onChange={(event) => chooseTransferLot(event.target.value)}>
                      {lookups.data?.paddyLots.filter((lot) => lot.quantityKg > 0).map((lot) => (
                        <MenuItem key={paddyOptionKey(lot)} value={paddyOptionKey(lot)}>
                          {lot.itemCode} · {lot.itemName} · {lot.warehouseName} · {formatQuantity(lot.quantityKg, 'kg')}
                        </MenuItem>
                      ))}
                    </TextField>
                  ) : (
                    <TextField select label="Item" value={transferItemId} onChange={(event) => setTransferItemId(event.target.value)}>
                      {transferItems.map((item) => <MenuItem key={item.id} value={item.id}>{item.code} · {item.name}</MenuItem>)}
                    </TextField>
                  )}
                  {transferType !== 'PADDY' && (
                    <TextField select label="Source warehouse" value={sourceWarehouseId} onChange={(event) => setSourceWarehouseId(event.target.value)}>
                      {warehouses.map((warehouse) => <MenuItem key={warehouse.id} value={warehouse.id}>{warehouse.name}</MenuItem>)}
                    </TextField>
                  )}
                  <TextField select label="Destination warehouse" value={destinationWarehouseId} onChange={(event) => setDestinationWarehouseId(event.target.value)}>
                    {warehouses.map((warehouse) => <MenuItem key={warehouse.id} value={warehouse.id}>{warehouse.name}</MenuItem>)}
                  </TextField>
                  <TextField label={`Quantity (${transferType === 'PACKAGING' ? 'pieces' : 'kg'})`} type="number" value={transferQuantity}
                    onChange={(event) => setTransferQuantity(event.target.value)} inputProps={{ min: 0, step: transferType === 'PACKAGING' ? 1 : 0.0001 }} />
                  <TextField label="Transfer reason" value={transferReason} onChange={(event) => setTransferReason(event.target.value)} inputProps={{ maxLength: 500 }} />
                  <Button variant="contained" disabled={transferMutation.isPending || !transferItemId || !sourceWarehouseId
                    || !destinationWarehouseId || sourceWarehouseId === destinationWarehouseId || !transferQuantity
                    || !transferReason.trim() || (transferType === 'PACKAGING' && !Number.isInteger(Number(transferQuantity)))} onClick={submitTransfer}>
                    {transferMutation.isPending ? 'Posting…' : 'Post transfer'}
                  </Button>
                </Stack>
              </CardContent>
            </Card>
          )}

          {canAdjust && (
            <Card sx={{ flex: 1 }}>
              <CardContent>
                <Typography variant="h3" sx={{ mb: 2 }}>Physical count / adjustment</Typography>
                <Stack spacing={2}>
                  <TextField select label="Inventory type" value={adjustmentType} onChange={(event) => {
                    setAdjustmentType(event.target.value as InventoryType);
                    setAdjustmentItemId(''); setAdjustmentLotId('');
                  }}>
                    {typeOptions.map((option) => <MenuItem key={option.value} value={option.value}>{option.label}</MenuItem>)}
                  </TextField>
                  {adjustmentType === 'PADDY' ? (
                    <TextField select label="Paddy lot and warehouse" value={adjustmentLotId} onChange={(event) => chooseAdjustmentLot(event.target.value)}>
                      {lookups.data?.paddyLots.map((lot) => (
                        <MenuItem key={paddyOptionKey(lot)} value={paddyOptionKey(lot)}>
                          {lot.itemCode} · {lot.itemName} · {lot.warehouseName} · {formatQuantity(lot.quantityKg, 'kg')}
                        </MenuItem>
                      ))}
                    </TextField>
                  ) : (
                    <>
                      <TextField select label="Item" value={adjustmentItemId} onChange={(event) => setAdjustmentItemId(event.target.value)}>
                        {adjustmentItems.map((item) => <MenuItem key={item.id} value={item.id}>{item.code} · {item.name}</MenuItem>)}
                      </TextField>
                      <TextField select label="Warehouse" value={adjustmentWarehouseId} onChange={(event) => setAdjustmentWarehouseId(event.target.value)}>
                        {warehouses.map((warehouse) => <MenuItem key={warehouse.id} value={warehouse.id}>{warehouse.name}</MenuItem>)}
                      </TextField>
                    </>
                  )}
                  <TextField label={`Physical count (${adjustmentType === 'PACKAGING' ? 'pieces' : 'kg'})`} type="number" value={countedQuantity}
                    onChange={(event) => setCountedQuantity(event.target.value)} inputProps={{ min: 0, step: adjustmentType === 'PACKAGING' ? 1 : 0.0001 }} />
                  {adjustmentType === 'PRODUCT' && (
                    <TextField label="Cost per kg for added stock (optional)" type="number" value={adjustmentUnitCost}
                      onChange={(event) => setAdjustmentUnitCost(event.target.value)}
                      inputProps={{ min: 0, step: 0.0001 }} />
                  )}
                  <TextField label="Adjustment reason" value={adjustmentReason} onChange={(event) => setAdjustmentReason(event.target.value)} inputProps={{ maxLength: 500 }} />
                  <Button variant="contained" color="secondary" disabled={adjustmentMutation.isPending || !adjustmentItemId
                    || !adjustmentWarehouseId || countedQuantity === '' || !adjustmentReason.trim()} onClick={submitAdjustment}>
                    {adjustmentMutation.isPending ? 'Posting…' : 'Post count adjustment'}
                  </Button>
                </Stack>
              </CardContent>
            </Card>
          )}
        </Stack>
      )}

      <Card>
        <CardContent>
          <Typography variant="h3" sx={{ mb: 1 }}>Ledger reconciliation</Typography>
          <Typography color="text.secondary" sx={{ mb: 2 }}>
            Physical-count adjustments are audited and post matching inventory transactions; balances are never overwritten without a ledger entry.
          </Typography>
          {reconciliation.isLoading && <CircularProgress size={24} aria-label="Checking inventory ledgers" />}
          {(reconciliation.data?.length ?? 0) === 0 && !reconciliation.isLoading && (
            <Alert severity="success">All filtered inventory balances agree with their transaction ledgers.</Alert>
          )}
          {(reconciliation.data?.length ?? 0) > 0 && (
            <Box sx={{ overflowX: 'auto' }}>
              <Table size="small">
                <TableHead><TableRow>
                  <TableCell>Type / item</TableCell><TableCell>Lot</TableCell><TableCell>Warehouse</TableCell>
                  <TableCell align="right">Balance</TableCell><TableCell align="right">Ledger</TableCell>
                  <TableCell align="right">Difference</TableCell><TableCell>Action</TableCell>
                </TableRow></TableHead>
                <TableBody>
                  {reconciliation.data?.map(({ stock, ledgerQuantity, difference }) => (
                    <TableRow key={`${stock.inventoryType}-${stock.itemId}-${stock.lotId ?? ''}-${stock.warehouseId}`}>
                      <TableCell>{stock.inventoryType} · {stock.itemCode} · {stock.itemName}</TableCell>
                      <TableCell>{stock.lotNumber ?? '—'}</TableCell><TableCell>{stock.warehouseName}</TableCell>
                      <TableCell align="right">{formatQuantity(stock.quantity, stock.unit)}</TableCell>
                      <TableCell align="right">{formatQuantity(ledgerQuantity, stock.unit)}</TableCell>
                      <TableCell align="right">{formatQuantity(difference, stock.unit)}</TableCell>
                      <TableCell>{canAdjust && <Button size="small" onClick={() => selectRowForAdjustment(stock)}>Count / adjust</Button>}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Box>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardContent>
          <Typography variant="h3" sx={{ mb: 2 }}>Inventory ledger</Typography>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ mb: 2 }}>
            <TextField label="From date" type="date" value={fromDate} onChange={(event) => setFromDate(event.target.value)} InputLabelProps={{ shrink: true }} />
            <TextField label="To date" type="date" value={toDate} onChange={(event) => setToDate(event.target.value)} InputLabelProps={{ shrink: true }} />
          </Stack>
          {ledger.isLoading && <CircularProgress size={24} aria-label="Loading inventory ledger" />}
          <Box sx={{ overflowX: 'auto' }}>
            <Table size="small">
              <TableHead><TableRow>
                <TableCell>Date</TableCell><TableCell>Type</TableCell><TableCell>Item / lot</TableCell>
                <TableCell>Warehouse</TableCell><TableCell>Transaction</TableCell><TableCell align="right">Change</TableCell>
                <TableCell>Reference / reason</TableCell>
              </TableRow></TableHead>
              <TableBody>
                {(ledger.data ?? []).map((row, index) => (
                  <TableRow key={`${row.inventoryType}-${row.itemId}-${row.warehouseId}-${row.effectiveDate}-${index}`}>
                    <TableCell>{new Date(`${row.effectiveDate}T00:00:00`).toLocaleDateString('en-IN')}</TableCell>
                    <TableCell>{row.inventoryType}</TableCell>
                    <TableCell>{row.itemCode} · {row.itemName}{row.lotNumber ? ` · ${row.lotNumber}` : ''}</TableCell>
                    <TableCell>{row.warehouseName}</TableCell><TableCell>{row.transactionType}</TableCell>
                    <TableCell align="right">{formatQuantity(row.quantityDelta, row.unit)}</TableCell>
                    <TableCell>{row.referenceNumber}{row.reason ? ` · ${row.reason}` : ''}</TableCell>
                  </TableRow>
                ))}
                {!ledger.isLoading && (ledger.data?.length ?? 0) === 0 && (
                  <TableRow><TableCell colSpan={7}>No inventory transactions match these filters.</TableCell></TableRow>
                )}
              </TableBody>
            </Table>
          </Box>
        </CardContent>
      </Card>
    </Stack>
  );
}
