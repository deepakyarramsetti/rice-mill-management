import { useMemo, useState } from 'react';
import axios from 'axios';
import {
  Alert, Box, Button, Card, CardContent, CircularProgress, Link, MenuItem, Stack, Table, TableBody,
  TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router-dom';
import { usePermission } from '../auth/authStore';
import {
  createCmrAgreement, createCmrBatch, loadCmrAgreements, loadCmrCharges, loadCmrChargeReceipts,
  loadCmrDeliveries, loadCmrLookups, loadCmrPaddyLedger, loadCmrPaddyStock, loadCmrProductLedger,
  loadCmrProductStock, loadCmrStatus,
  postCmrDelivery, receiveCmrPaddy, recordCmrChargeReceipt, type CmrEntitlement,
} from './cmrApi';

const today = new Date().toISOString().slice(0, 10);
const categories = ['RICE', 'HUSK', 'BRAN', 'BROKEN_RICE', 'OTHER'];
const initialEntitlements = () => categories.map((outputCategory) => ({ outputCategory, clientPercent: '' }));
const emptyDeliveryLine = () => ({ productId: '', warehouseId: '', quantityKg: '' });

function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message ?? error.message;
  }
  return error instanceof Error ? error.message : 'The custom milling request failed.';
}

export default function CmrPage() {
  const queryClient = useQueryClient();
  const canManage = usePermission('CMR_MANAGE');
  const canDeliver = usePermission('CMR_DELIVER');
  const canReceive = usePermission('CMR_RECEIVE');
  const [agreementNumber, setAgreementNumber] = useState('');
  const [ownerName, setOwnerName] = useState('');
  const [ownerCode, setOwnerCode] = useState('');
  const [ownerContact, setOwnerContact] = useState('');
  const [targetOtr, setTargetOtr] = useState('');
  const [chargePerQuintal, setChargePerQuintal] = useState('');
  const [entitlements, setEntitlements] = useState<{ outputCategory: string; clientPercent: string }[]>(initialEntitlements);
  const [receiptAgreementId, setReceiptAgreementId] = useState('');
  const [receiptLotNumber, setReceiptLotNumber] = useState('');
  const [receiptVarietyId, setReceiptVarietyId] = useState('');
  const [receiptWarehouseId, setReceiptWarehouseId] = useState('');
  const [receiptDate, setReceiptDate] = useState(today);
  const [receiptQuantity, setReceiptQuantity] = useState('');
  const [receiptRemarks, setReceiptRemarks] = useState('');
  const [batchLotId, setBatchLotId] = useState('');
  const [batchDate, setBatchDate] = useState(today);
  const [batchQuantity, setBatchQuantity] = useState('');
  const [batchOutputWarehouse, setBatchOutputWarehouse] = useState('');
  const [batchMachineId, setBatchMachineId] = useState('');
  const [batchLine, setBatchLine] = useState('');
  const [batchOperator, setBatchOperator] = useState('');
  const [batchRemarks, setBatchRemarks] = useState('');
  const [deliveryAgreementId, setDeliveryAgreementId] = useState('');
  const [deliveryDate, setDeliveryDate] = useState(today);
  const [deliveryReceipt, setDeliveryReceipt] = useState('');
  const [deliveryRemarks, setDeliveryRemarks] = useState('');
  const [deliveryLines, setDeliveryLines] = useState([emptyDeliveryLine()]);
  const [chargeAgreementId, setChargeAgreementId] = useState('');
  const [chargeDate, setChargeDate] = useState(today);
  const [chargeAmount, setChargeAmount] = useState('');
  const [chargeMode, setChargeMode] = useState('BANK_TRANSFER');
  const [chargeReference, setChargeReference] = useState('');

  const status = useQuery({ queryKey: ['cmr', 'status'], queryFn: loadCmrStatus });
  const enabled = status.data?.enabled === true;
  const lookups = useQuery({ queryKey: ['cmr', 'lookups'], queryFn: loadCmrLookups, enabled });
  const agreements = useQuery({ queryKey: ['cmr', 'agreements'], queryFn: loadCmrAgreements, enabled });
  const paddyStock = useQuery({ queryKey: ['cmr', 'paddy-stock'], queryFn: loadCmrPaddyStock, enabled });
  const paddyLedger = useQuery({ queryKey: ['cmr', 'paddy-ledger'], queryFn: loadCmrPaddyLedger, enabled });
  const productStock = useQuery({ queryKey: ['cmr', 'product-stock'], queryFn: loadCmrProductStock, enabled });
  const productLedger = useQuery({ queryKey: ['cmr', 'product-ledger'], queryFn: loadCmrProductLedger, enabled });
  const deliveries = useQuery({ queryKey: ['cmr', 'deliveries'], queryFn: loadCmrDeliveries, enabled });
  const charges = useQuery({ queryKey: ['cmr', 'charges'], queryFn: loadCmrCharges, enabled });
  const chargeReceipts = useQuery({ queryKey: ['cmr', 'charge-receipts'], queryFn: loadCmrChargeReceipts, enabled });
  const refresh = async () => queryClient.invalidateQueries({ queryKey: ['cmr'] });

  const agreementMutation = useMutation({
    mutationFn: createCmrAgreement,
    onSuccess: async () => {
      setAgreementNumber('');
      setOwnerName('');
      setOwnerCode('');
      setOwnerContact('');
      setTargetOtr('');
      setChargePerQuintal('');
      setEntitlements(initialEntitlements());
      await refresh();
    },
  });
  const paddyReceiptMutation = useMutation({
    mutationFn: receiveCmrPaddy,
    onSuccess: async () => {
      setReceiptLotNumber('');
      setReceiptQuantity('');
      setReceiptRemarks('');
      await refresh();
    },
  });
  const batchMutation = useMutation({
    mutationFn: createCmrBatch,
    onSuccess: async () => {
      setBatchLotId('');
      setBatchQuantity('');
      setBatchOperator('');
      await refresh();
    },
  });
  const deliveryMutation = useMutation({
    mutationFn: postCmrDelivery,
    onSuccess: async () => {
      setDeliveryReceipt('');
      setDeliveryRemarks('');
      setDeliveryLines([emptyDeliveryLine()]);
      await refresh();
    },
  });
  const chargeMutation = useMutation({
    mutationFn: recordCmrChargeReceipt,
    onSuccess: async () => {
      setChargeAmount('');
      setChargeReference('');
      await refresh();
    },
  });

  const selectedPaddyLot = useMemo(
    () => paddyStock.data?.find((lot) => String(lot.id) === batchLotId),
    [batchLotId, paddyStock.data],
  );
  const visibleProductStock = productStock.data ?? [];
  const activeError = agreementMutation.error ?? paddyReceiptMutation.error ?? batchMutation.error
    ?? deliveryMutation.error ?? chargeMutation.error ?? status.error ?? lookups.error ?? agreements.error
    ?? paddyStock.error ?? paddyLedger.error ?? productStock.error ?? productLedger.error
    ?? deliveries.error ?? charges.error ?? chargeReceipts.error;
  const hasLoadError = status.isError || lookups.isError || agreements.isError || paddyStock.isError
    || paddyLedger.isError || productStock.isError || productLedger.isError
    || deliveries.isError || charges.isError || chargeReceipts.isError;
  const saving = agreementMutation.isPending || paddyReceiptMutation.isPending || batchMutation.isPending
    || deliveryMutation.isPending || chargeMutation.isPending;

  const submitAgreement = () => {
    if (entitlements.some((item) => item.clientPercent.trim() === '')) return;
    agreementMutation.mutate({
      agreementNumber, ownerName, ownerCode, ownerContact,
      targetOtrPercent: Number(targetOtr),
      millingChargePerQuintal: Number(chargePerQuintal),
      entitlements: entitlements.map((item): CmrEntitlement => ({
        outputCategory: item.outputCategory,
        clientPercent: Number(item.clientPercent),
      })),
    });
  };

  const submitDelivery = () => {
    deliveryMutation.mutate({
      agreementId: Number(deliveryAgreementId),
      deliveryDate,
      receiptReference: deliveryReceipt,
      remarks: deliveryRemarks,
      lines: deliveryLines.map((line) => ({
        productId: Number(line.productId),
        warehouseId: Number(line.warehouseId),
        quantityKg: Number(line.quantityKg),
      })),
    });
  };

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box>
        <Typography variant="h1">Custom milling</Typography>
        <Typography color="text.secondary" sx={{ mt: 0.75 }}>
          Client-owned paddy and products stay separate from mill-owned stock. Configure each agreement's terms and entitlements.
        </Typography>
      </Box>
      {activeError && <Alert severity="error">{getErrorMessage(activeError)}</Alert>}
      {status.isLoading && <CircularProgress aria-label="Loading custom milling status" />}
      {status.data && !enabled && (
        <Alert severity="info">
          Custom milling is disabled. Set the backend environment variable <code>CMR_ENABLED=true</code> and restart the API to enable this module.
        </Alert>
      )}
      {enabled && (
        <>
          {hasLoadError && <Alert severity="error">Some custom milling data could not be loaded. Refresh the page after resolving the API error.</Alert>}
          {(lookups.isLoading || agreements.isLoading) && <CircularProgress aria-label="Loading custom milling data" />}

          {canManage && lookups.data && (
            <Card>
              <CardContent>
                <Typography variant="h3" sx={{ mb: 2 }}>Create agreement</Typography>
                <Stack spacing={2}>
                  <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
                    <TextField label="Agreement number" value={agreementNumber} onChange={(event) => setAgreementNumber(event.target.value)} />
                    <TextField label="Owner name" value={ownerName} onChange={(event) => setOwnerName(event.target.value)} />
                    <TextField label="Owner code" value={ownerCode} onChange={(event) => setOwnerCode(event.target.value)} />
                    <TextField label="Owner contact" value={ownerContact} onChange={(event) => setOwnerContact(event.target.value)} />
                  </Stack>
                  <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
                    <TextField label="Target OTR (%)" type="number" value={targetOtr} onChange={(event) => setTargetOtr(event.target.value)} inputProps={{ min: 0, max: 100, step: '0.01' }} />
                    <TextField label="Milling charge (₹ / quintal)" type="number" value={chargePerQuintal} onChange={(event) => setChargePerQuintal(event.target.value)} inputProps={{ min: 0, step: '0.01' }} />
                  </Stack>
                  <Typography variant="h4">Client share by output category (%)</Typography>
                  <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} useFlexGap flexWrap="wrap">
                    {entitlements.map((item, index) => (
                      <TextField key={item.outputCategory} label={`${item.outputCategory.replaceAll('_', ' ')} share`}
                        type="number" value={item.clientPercent}
                        onChange={(event) => setEntitlements((current) => current.map((entry, position) =>
                          position === index ? { ...entry, clientPercent: event.target.value } : entry))}
                        inputProps={{ min: 0, max: 100, step: '0.01' }} />
                    ))}
                  </Stack>
                  <Button variant="contained" disabled={saving || !agreementNumber.trim() || !ownerName.trim()
                    || !ownerCode.trim() || targetOtr.trim() === '' || chargePerQuintal.trim() === ''
                    || Number(targetOtr) <= 0 || Number(targetOtr) > 100
                    || Number(chargePerQuintal) < 0 || entitlements.some((item) => item.clientPercent === ''
                      || Number(item.clientPercent) < 0 || Number(item.clientPercent) > 100)}
                    onClick={submitAgreement}>Save agreement terms</Button>
                </Stack>
              </CardContent>
            </Card>
          )}

          {canManage && lookups.data && (
            <Card>
              <CardContent>
                <Typography variant="h3" sx={{ mb: 2 }}>Receive client-owned paddy</Typography>
                <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} useFlexGap flexWrap="wrap">
                  <TextField select label="Agreement" value={receiptAgreementId} onChange={(event) => setReceiptAgreementId(event.target.value)} sx={{ minWidth: 210 }}>
                    {(agreements.data ?? []).filter((item) => item.active).map((agreement) =>
                      <MenuItem key={agreement.id} value={agreement.id}>{agreement.agreementNumber} · {agreement.ownerName}</MenuItem>)}
                  </TextField>
                  <TextField label="Paddy lot number" value={receiptLotNumber} onChange={(event) => setReceiptLotNumber(event.target.value)} />
                  <TextField select label="Variety" value={receiptVarietyId} onChange={(event) => setReceiptVarietyId(event.target.value)} sx={{ minWidth: 180 }}>
                    {lookups.data.varieties.map((item) => <MenuItem key={item.id} value={item.id}>{item.name}</MenuItem>)}
                  </TextField>
                  <TextField select label="Warehouse" value={receiptWarehouseId} onChange={(event) => setReceiptWarehouseId(event.target.value)} sx={{ minWidth: 180 }}>
                    {lookups.data.warehouses.map((item) => <MenuItem key={item.id} value={item.id}>{item.name}</MenuItem>)}
                  </TextField>
                  <TextField label="Received date" type="date" value={receiptDate} onChange={(event) => setReceiptDate(event.target.value)} InputLabelProps={{ shrink: true }} />
                  <TextField label="Quantity (kg)" type="number" value={receiptQuantity} onChange={(event) => setReceiptQuantity(event.target.value)} inputProps={{ min: 0, step: '0.001' }} />
                  <TextField label="Remarks" value={receiptRemarks} onChange={(event) => setReceiptRemarks(event.target.value)} />
                  <Button variant="contained" disabled={saving || !receiptAgreementId || !receiptLotNumber.trim()
                    || !receiptVarietyId || !receiptWarehouseId || !receiptDate || Number(receiptQuantity) <= 0}
                    onClick={() => paddyReceiptMutation.mutate({
                      agreementId: Number(receiptAgreementId), lotNumber: receiptLotNumber, varietyId: Number(receiptVarietyId),
                      warehouseId: Number(receiptWarehouseId), receivedDate: receiptDate, quantityKg: Number(receiptQuantity),
                      remarks: receiptRemarks,
                    })}>Post paddy receipt</Button>
                </Stack>
              </CardContent>
            </Card>
          )}

          {canManage && paddyStock.data && lookups.data && (
            <Card>
              <CardContent>
                <Typography variant="h3" sx={{ mb: 2 }}>Start linked production batch</Typography>
                <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} useFlexGap flexWrap="wrap">
                  <TextField select label="Client paddy lot" value={batchLotId} onChange={(event) => {
                    const lot = paddyStock.data?.find((item) => String(item.id) === event.target.value);
                    setBatchLotId(event.target.value);
                    setBatchQuantity(lot ? String(lot.availableKg) : '');
                  }} sx={{ minWidth: 280 }}>
                    {paddyStock.data.filter((lot) => lot.availableKg > 0).map((lot) =>
                      <MenuItem key={lot.id} value={lot.id}>
                        {lot.agreementNumber} · {lot.lotNumber} · {lot.availableKg} kg
                      </MenuItem>)}
                  </TextField>
                  <TextField label="Production date" type="date" value={batchDate} onChange={(event) => setBatchDate(event.target.value)} InputLabelProps={{ shrink: true }} />
                  <TextField label="Input (kg)" type="number" value={batchQuantity} onChange={(event) => setBatchQuantity(event.target.value)} inputProps={{ min: 0, step: '0.001', max: selectedPaddyLot?.availableKg }} />
                  <TextField select label="Output warehouse" value={batchOutputWarehouse} onChange={(event) => setBatchOutputWarehouse(event.target.value)} sx={{ minWidth: 180 }}>
                    {lookups.data.warehouses.map((item) => <MenuItem key={item.id} value={item.id}>{item.name}</MenuItem>)}
                  </TextField>
                  <TextField select label="Machine (optional)" value={batchMachineId} onChange={(event) => setBatchMachineId(event.target.value)} sx={{ minWidth: 180 }}>
                    <MenuItem value="">Unassigned</MenuItem>
                    {lookups.data.machines.map((item) => <MenuItem key={item.id} value={item.id}>{item.name}</MenuItem>)}
                  </TextField>
                  <TextField label="Production line" value={batchLine} onChange={(event) => setBatchLine(event.target.value)} />
                  <TextField label="Operator" value={batchOperator} onChange={(event) => setBatchOperator(event.target.value)} />
                  <TextField label="Remarks" value={batchRemarks} onChange={(event) => setBatchRemarks(event.target.value)} />
                  <Button variant="contained" disabled={saving || !selectedPaddyLot || !batchDate || Number(batchQuantity) <= 0
                    || Number(batchQuantity) > (selectedPaddyLot?.availableKg ?? 0) || !batchOutputWarehouse || !batchOperator.trim()}
                    onClick={() => selectedPaddyLot && batchMutation.mutate({
                      productionDate: batchDate, cmrPaddyLotId: selectedPaddyLot.id,
                      inputWarehouseId: selectedPaddyLot.warehouseId, outputWarehouseId: Number(batchOutputWarehouse),
                      paddyInputKg: Number(batchQuantity), productionLine: batchLine,
                      machineId: batchMachineId ? Number(batchMachineId) : null,
                      operatorName: batchOperator, remarks: batchRemarks,
                    })}>Start batch</Button>
                </Stack>
                {batchMutation.data && (
                  <Alert severity="success" sx={{ mt: 2 }}>
                    Production batch {batchMutation.data.batchNumber} created. Complete outputs and review actual OTR in the
                    {' '}<Link component={RouterLink} to="/production">Production workflow</Link>.
                  </Alert>
                )}
              </CardContent>
            </Card>
          )}

          {canDeliver && productStock.data && lookups.data && (
            <Card>
              <CardContent>
                <Typography variant="h3" sx={{ mb: 2 }}>Deliver client-entitled products</Typography>
                <Stack spacing={2}>
                  <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} useFlexGap flexWrap="wrap">
                    <TextField select label="Agreement" value={deliveryAgreementId} onChange={(event) => setDeliveryAgreementId(event.target.value)} sx={{ minWidth: 220 }}>
                      {(agreements.data ?? []).filter((item) => item.active).map((agreement) =>
                        <MenuItem key={agreement.id} value={agreement.id}>{agreement.agreementNumber} · {agreement.ownerName}</MenuItem>)}
                    </TextField>
                    <TextField label="Delivery date" type="date" value={deliveryDate} onChange={(event) => setDeliveryDate(event.target.value)} InputLabelProps={{ shrink: true }} />
                    <TextField label="Delivery receipt reference" value={deliveryReceipt} onChange={(event) => setDeliveryReceipt(event.target.value)} />
                    <TextField label="Remarks" value={deliveryRemarks} onChange={(event) => setDeliveryRemarks(event.target.value)} />
                  </Stack>
                  {deliveryLines.map((line, index) => {
                    const available = visibleProductStock.filter((stock) => stock.agreementId === Number(deliveryAgreementId));
                    const availableProducts = available.filter((stock, position) =>
                      available.findIndex((item) => item.productId === stock.productId) === position).map((stock) => ({
                      ...stock,
                      quantityKg: available.filter((item) => item.productId === stock.productId)
                        .reduce((sum, item) => sum + item.quantityKg, 0),
                    }));
                    return (
                      <Stack key={index} direction={{ xs: 'column', md: 'row' }} spacing={1.5}>
                        <TextField select label="Product" value={line.productId}
                          onChange={(event) => setDeliveryLines((current) => current.map((item, position) =>
                            position === index ? { ...item, productId: event.target.value, warehouseId: '' } : item))}
                          sx={{ minWidth: 220 }}>
                          {availableProducts.map((stock) => <MenuItem key={stock.productId}
                            value={stock.productId}>{stock.productName} · {stock.quantityKg} kg</MenuItem>)}
                        </TextField>
                        <TextField select label="Warehouse" value={line.warehouseId}
                          onChange={(event) => setDeliveryLines((current) => current.map((item, position) =>
                            position === index ? { ...item, warehouseId: event.target.value } : item))}
                          sx={{ minWidth: 180 }}>
                          {available.filter((stock) => String(stock.productId) === line.productId).map((stock) =>
                            <MenuItem key={stock.warehouseId} value={stock.warehouseId}>{stock.warehouseName} · {stock.quantityKg} kg</MenuItem>)}
                        </TextField>
                        <TextField label="Quantity (kg)" type="number" value={line.quantityKg}
                          onChange={(event) => setDeliveryLines((current) => current.map((item, position) =>
                            position === index ? { ...item, quantityKg: event.target.value } : item))}
                          inputProps={{ min: 0, step: '0.001' }} />
                        <Button color="error" disabled={deliveryLines.length === 1}
                          onClick={() => setDeliveryLines((current) => current.filter((_, position) => position !== index))}>Remove</Button>
                      </Stack>
                    );
                  })}
                  <Stack direction="row" spacing={1}>
                    <Button onClick={() => setDeliveryLines((current) => [...current, emptyDeliveryLine()])}>Add line</Button>
                    <Button variant="contained" disabled={saving || !deliveryAgreementId || !deliveryReceipt.trim()
                      || deliveryLines.some((line) => !line.productId || !line.warehouseId || Number(line.quantityKg) <= 0)}
                      onClick={submitDelivery}>Post delivery</Button>
                  </Stack>
                </Stack>
              </CardContent>
            </Card>
          )}

          {canReceive && agreements.data && (
            <Card>
              <CardContent>
                <Typography variant="h3" sx={{ mb: 2 }}>Record milling-charge receipt</Typography>
                <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} useFlexGap flexWrap="wrap">
                  <TextField select label="Agreement" value={chargeAgreementId} onChange={(event) => setChargeAgreementId(event.target.value)} sx={{ minWidth: 220 }}>
                    {agreements.data.filter((item) => item.active && item.chargesOutstanding > 0).map((agreement) =>
                      <MenuItem key={agreement.id} value={agreement.id}>
                        {agreement.agreementNumber} · outstanding ₹{agreement.chargesOutstanding}
                      </MenuItem>)}
                  </TextField>
                  <TextField label="Receipt date" type="date" value={chargeDate} onChange={(event) => setChargeDate(event.target.value)} InputLabelProps={{ shrink: true }} />
                  <TextField label="Amount (₹)" type="number" value={chargeAmount} onChange={(event) => setChargeAmount(event.target.value)} inputProps={{ min: 0, step: '0.01' }} />
                  <TextField select label="Payment mode" value={chargeMode} onChange={(event) => setChargeMode(event.target.value)} sx={{ minWidth: 180 }}>
                    {['CASH', 'BANK_TRANSFER', 'UPI', 'CHEQUE', 'OTHER'].map((mode) => <MenuItem key={mode} value={mode}>{mode.replaceAll('_', ' ')}</MenuItem>)}
                  </TextField>
                  <TextField label="Reference number" value={chargeReference} onChange={(event) => setChargeReference(event.target.value)} />
                  <Button variant="contained" disabled={saving || !chargeAgreementId || Number(chargeAmount) <= 0 || !chargeDate}
                    onClick={() => chargeMutation.mutate({
                      agreementId: Number(chargeAgreementId), receiptDate: chargeDate,
                      amount: Number(chargeAmount), paymentMode: chargeMode, referenceNumber: chargeReference,
                    })}>Post receipt</Button>
                </Stack>
              </CardContent>
            </Card>
          )}

          <Card>
            <CardContent>
              <Typography variant="h3" sx={{ mb: 2 }}>Agreements and balances</Typography>
              <DataTable headers={['Agreement / Owner', 'Target OTR', 'Rate / quintal', 'Paddy (kg)', 'Client product (kg)', 'Charges due']}>
                {(agreements.data ?? []).map((item) => (
                  <TableRow key={item.id}>
                    <TableCell>{item.agreementNumber} · {item.ownerName} ({item.ownerCode})</TableCell>
                    <TableCell>{item.targetOtrPercent}%</TableCell>
                    <TableCell>₹{item.millingChargePerQuintal}</TableCell>
                    <TableCell>{item.paddyAvailableKg}</TableCell>
                    <TableCell>{item.productAvailableKg}</TableCell>
                    <TableCell>₹{item.chargesOutstanding}</TableCell>
                  </TableRow>
                ))}
              </DataTable>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h3" sx={{ mb: 2 }}>Client-owned paddy lots</Typography>
              <DataTable headers={['Agreement / Owner', 'Lot', 'Variety', 'Warehouse', 'Received (kg)', 'Available (kg)', 'Consumed (kg)', 'Status']}>
                {(paddyStock.data ?? []).map((item) => (
                  <TableRow key={item.id}>
                    <TableCell>{item.agreementNumber} · {item.ownerName}</TableCell><TableCell>{item.lotNumber}</TableCell>
                    <TableCell>{item.varietyName}</TableCell><TableCell>{item.warehouseName}</TableCell>
                    <TableCell>{item.receivedKg}</TableCell><TableCell>{item.availableKg}</TableCell>
                    <TableCell>{item.consumedKg}</TableCell><TableCell>{item.status}</TableCell>
                  </TableRow>
                ))}
              </DataTable>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h3" sx={{ mb: 2 }}>Client-owned paddy ledger</Typography>
              <DataTable headers={['Date / time', 'Agreement', 'Lot', 'Variety', 'Warehouse', 'Movement', 'Quantity (kg)', 'Batch / source']}>
                {(paddyLedger.data ?? []).map((item) => (
                  <TableRow key={item.id}>
                    <TableCell>{new Date(item.occurredAt).toLocaleString('en-IN', { timeZone: 'Asia/Kolkata' })}</TableCell>
                    <TableCell>{item.agreementNumber}</TableCell><TableCell>{item.itemReference}</TableCell>
                    <TableCell>{item.itemName}</TableCell><TableCell>{item.warehouseName}</TableCell>
                    <TableCell>{item.transactionType.replaceAll('_', ' ')}</TableCell>
                    <TableCell>{item.quantityDeltaKg}</TableCell><TableCell>{item.sourceReference || '—'}</TableCell>
                  </TableRow>
                ))}
              </DataTable>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h3" sx={{ mb: 2 }}>Client-entitled product stock</Typography>
              <DataTable headers={['Agreement / Owner', 'Product', 'Warehouse', 'Available (kg)']}>
                {visibleProductStock.map((item, index) => (
                  <TableRow key={`${item.agreementId}-${item.productId}-${item.warehouseId}-${index}`}>
                    <TableCell>{item.agreementNumber} · {item.ownerName}</TableCell>
                    <TableCell>{item.productName} ({item.productCode})</TableCell>
                    <TableCell>{item.warehouseName}</TableCell><TableCell>{item.quantityKg}</TableCell>
                  </TableRow>
                ))}
              </DataTable>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h3" sx={{ mb: 2 }}>Client-owned product ledger</Typography>
              <DataTable headers={['Date / time', 'Agreement', 'Product', 'Warehouse', 'Movement', 'Quantity (kg)', 'Batch / delivery']}>
                {(productLedger.data ?? []).map((item) => (
                  <TableRow key={item.id}>
                    <TableCell>{new Date(item.occurredAt).toLocaleString('en-IN', { timeZone: 'Asia/Kolkata' })}</TableCell>
                    <TableCell>{item.agreementNumber}</TableCell><TableCell>{item.itemName} ({item.itemReference})</TableCell>
                    <TableCell>{item.warehouseName}</TableCell><TableCell>{item.transactionType.replaceAll('_', ' ')}</TableCell>
                    <TableCell>{item.quantityDeltaKg}</TableCell><TableCell>{item.sourceReference || '—'}</TableCell>
                  </TableRow>
                ))}
              </DataTable>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h3" sx={{ mb: 2 }}>Milling charges receivable</Typography>
              <DataTable headers={['Date', 'Agreement / Owner', 'Batch', 'Input (kg)', 'Charge', 'Settled', 'Outstanding']}>
                {(charges.data ?? []).map((item) => (
                  <TableRow key={item.id}>
                    <TableCell>{item.chargeDate}</TableCell><TableCell>{item.agreementNumber} · {item.ownerName}</TableCell>
                    <TableCell>{item.batchNumber}</TableCell><TableCell>{item.inputQuantityKg}</TableCell>
                    <TableCell>₹{item.amount}</TableCell><TableCell>₹{item.settledAmount}</TableCell>
                    <TableCell>₹{item.outstandingAmount}</TableCell>
                  </TableRow>
                ))}
              </DataTable>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h3" sx={{ mb: 2 }}>Delivery receipts</Typography>
              <DataTable headers={['Date', 'Delivery', 'Agreement / Owner', 'Receipt reference', 'Quantity (kg)']}>
                {(deliveries.data ?? []).map((item) => (
                  <TableRow key={item.id}>
                    <TableCell>{item.deliveryDate}</TableCell><TableCell>{item.deliveryNumber}</TableCell>
                    <TableCell>{item.agreementNumber} · {item.ownerName}</TableCell>
                    <TableCell>{item.receiptReference}</TableCell><TableCell>{item.quantityKg}</TableCell>
                  </TableRow>
                ))}
              </DataTable>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h3" sx={{ mb: 2 }}>Charge receipts</Typography>
              <DataTable headers={['Date', 'Receipt', 'Agreement', 'Amount', 'Mode', 'Reference']}>
                {(chargeReceipts.data ?? []).map((item) => (
                  <TableRow key={item.id}>
                    <TableCell>{item.receiptDate}</TableCell><TableCell>{item.receiptNumber}</TableCell>
                    <TableCell>{agreements.data?.find((agreement) => agreement.id === item.agreementId)?.agreementNumber ?? item.agreementId}</TableCell>
                    <TableCell>₹{item.amount}</TableCell><TableCell>{item.paymentMode}</TableCell>
                    <TableCell>{item.referenceNumber ?? '—'}</TableCell>
                  </TableRow>
                ))}
              </DataTable>
            </CardContent>
          </Card>
        </>
      )}
    </Stack>
  );
}

function DataTable({ headers, children }: { headers: string[]; children: React.ReactNode }) {
  return (
    <Box sx={{ overflowX: 'auto' }}>
      <Table size="small">
        <TableHead><TableRow>{headers.map((header) => <TableCell key={header}>{header}</TableCell>)}</TableRow></TableHead>
        <TableBody>{children}</TableBody>
      </Table>
    </Box>
  );
}
