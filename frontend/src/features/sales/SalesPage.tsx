import { useEffect, useState } from 'react';
import axios from 'axios';
import {
  Alert, Box, Button, Card, CardContent, CircularProgress, Dialog, DialogActions, DialogContent,
  DialogTitle, MenuItem, Stack, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { usePermission } from '../auth/authStore';
import {
  cancelSalesOrder, createSalesOrder, loadSalesInvoice, loadSalesInvoices, loadSalesLookups,
  loadSalesOrder, loadSalesOrders, loadSalesDispatches, postSalesDispatch, postSalesReturn, updateMillState,
  updateSalesInvoiceDraft, finalizeSalesInvoice, cancelSalesDispatch,
} from './salesApi';

const today = () => {
  const date = new Date();
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
};

function errorText(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) return error.response?.data?.message ?? error.message;
  return error instanceof Error ? error.message : 'The sales request failed.';
}

function currency(value: number): string {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(value);
}

interface DraftLine {
  productId: string;
  gradeId: string;
  warehouseId: string;
  quantityKg: string;
  ratePerKg: string;
  discountAmount: string;
}

const emptyLine = (): DraftLine => ({
  productId: '', gradeId: '', warehouseId: '', quantityKg: '', ratePerKg: '', discountAmount: '0',
});

const gstStates = [
  ['01', 'Jammu and Kashmir'], ['02', 'Himachal Pradesh'], ['03', 'Punjab'], ['04', 'Chandigarh'],
  ['05', 'Uttarakhand'], ['06', 'Haryana'], ['07', 'Delhi'], ['08', 'Rajasthan'], ['09', 'Uttar Pradesh'],
  ['10', 'Bihar'], ['11', 'Sikkim'], ['12', 'Arunachal Pradesh'], ['13', 'Nagaland'], ['14', 'Manipur'],
  ['15', 'Mizoram'], ['16', 'Tripura'], ['17', 'Meghalaya'], ['18', 'Assam'], ['19', 'West Bengal'],
  ['20', 'Jharkhand'], ['21', 'Odisha'], ['22', 'Chhattisgarh'], ['23', 'Madhya Pradesh'], ['24', 'Gujarat'],
  ['27', 'Maharashtra'], ['28', 'Andhra Pradesh'], ['29', 'Karnataka'], ['30', 'Goa'], ['31', 'Lakshadweep'],
  ['32', 'Kerala'], ['33', 'Tamil Nadu'], ['34', 'Puducherry'], ['35', 'Andaman and Nicobar Islands'],
  ['36', 'Telangana'], ['37', 'Andhra Pradesh (new code)'], ['38', 'Ladakh'],
];

export default function SalesPage() {
  const client = useQueryClient();
  const canManageMill = usePermission('USER_MANAGE');
  const canCreateSales = usePermission('SALES_CREATE');
  const canCompleteDispatch = usePermission('DISPATCH_COMPLETE');
  const canViewDispatch = usePermission('DISPATCH_VIEW');
  const canReturnSales = usePermission('SALES_RETURN');
  const canFinalizeInvoice = usePermission('SALES_INVOICE_FINALIZE');
  const lookups = useQuery({ queryKey: ['sales', 'lookups'], queryFn: loadSalesLookups });
  const orders = useQuery({ queryKey: ['sales', 'orders'], queryFn: loadSalesOrders });
  const invoices = useQuery({ queryKey: ['sales', 'invoices'], queryFn: loadSalesInvoices });
  const dispatches = useQuery({
    queryKey: ['sales', 'dispatches'],
    queryFn: loadSalesDispatches,
    enabled: canViewDispatch,
  });
  const [customerId, setCustomerId] = useState('');
  const [orderDate, setOrderDate] = useState(today());
  const [deliveryDate, setDeliveryDate] = useState('');
  const [paymentTerms, setPaymentTerms] = useState('');
  const [remarks, setRemarks] = useState('');
  const [draftLines, setDraftLines] = useState<DraftLine[]>([emptyLine()]);
  const [selectedOrderId, setSelectedOrderId] = useState<number | null>(null);
  const [dispatchDate, setDispatchDate] = useState(today());
  const [vehicleNumber, setVehicleNumber] = useState('');
  const [driverName, setDriverName] = useState('');
  const [tareWeight, setTareWeight] = useState('');
  const [dispatchQuantities, setDispatchQuantities] = useState<Record<number, string>>({});
  const [ewayBillNumber, setEwayBillNumber] = useState('');
  const [cancelReason, setCancelReason] = useState('');
  const [selectedInvoiceId, setSelectedInvoiceId] = useState<number | null>(null);
  const [draftRemarks, setDraftRemarks] = useState('');
  const [draftInvoiceLines, setDraftInvoiceLines] = useState<Record<number, { ratePerKg: string; discountAmount: string }>>({});
  const [dispatchCancelReason, setDispatchCancelReason] = useState('');
  const [returnLineId, setReturnLineId] = useState('');
  const [returnQuantity, setReturnQuantity] = useState('');
  const [returnReason, setReturnReason] = useState('');
  const [success, setSuccess] = useState('');

  const orderDetail = useQuery({
    queryKey: ['sales', 'order', selectedOrderId],
    queryFn: () => loadSalesOrder(selectedOrderId!),
    enabled: selectedOrderId !== null,
  });
  const millStateMutation = useMutation({
    mutationFn: updateMillState,
    onSuccess: async (result) => {
      setSuccess(`Mill GST state set to ${result.stateCode}.`);
      await client.invalidateQueries({ queryKey: ['sales', 'lookups'] });
    },
  });
  const invoiceDetail = useQuery({
    queryKey: ['sales', 'invoice', selectedInvoiceId],
    queryFn: () => loadSalesInvoice(selectedInvoiceId!),
    enabled: selectedInvoiceId !== null,
  });

  useEffect(() => {
    if (!orderDetail.data) return;
    setDispatchQuantities(Object.fromEntries(orderDetail.data.lines.map((line) => [
      line.id, Math.max(0, line.quantityKg - line.dispatchedQuantityKg).toString(),
    ])));
  }, [orderDetail.data]);

  useEffect(() => {
    if (!invoiceDetail.data) return;
    setDraftRemarks(invoiceDetail.data.remarks ?? '');
    setDraftInvoiceLines(Object.fromEntries(invoiceDetail.data.lines.map((line) => [
      line.id, { ratePerKg: String(line.ratePerKg), discountAmount: String(line.discountAmount) },
    ])));
  }, [invoiceDetail.data]);

  const refresh = async () => {
    await Promise.all([
      client.invalidateQueries({ queryKey: ['sales', 'orders'] }),
      client.invalidateQueries({ queryKey: ['sales', 'invoices'] }),
      client.invalidateQueries({ queryKey: ['sales', 'dispatches'] }),
      client.invalidateQueries({ queryKey: ['inventory', 'balances'] }),
      client.invalidateQueries({ queryKey: ['inventory', 'ledger'] }),
      client.invalidateQueries({ queryKey: ['inventory', 'reconciliation'] }),
      selectedOrderId ? client.invalidateQueries({ queryKey: ['sales', 'order', selectedOrderId] }) : Promise.resolve(),
    ]);
  };
  const createMutation = useMutation({
    mutationFn: createSalesOrder,
    onSuccess: async (created) => {
      setSuccess(`Sales order ${created.orderNumber} created.`);
      setDraftLines([emptyLine()]);
      setCustomerId('');
      await refresh();
    },
  });
  const dispatchMutation = useMutation({
    mutationFn: ({ id, body }: { id: number; body: Parameters<typeof postSalesDispatch>[1] }) => postSalesDispatch(id, body),
    onSuccess: async (result) => {
      setSuccess(`Dispatch ${result.dispatchNumber} posted. Draft invoice ${result.invoiceId} has no final number. Draft total: ${currency(result.invoiceTotal)}.`);
      setVehicleNumber('');
      setDriverName('');
      setTareWeight('');
      setEwayBillNumber('');
      await refresh();
    },
  });
  const cancelMutation = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => cancelSalesOrder(id, reason),
    onSuccess: async (result) => {
      setSuccess(`Sales order ${result.orderNumber} cancelled.`);
      setCancelReason('');
      await refresh();
    },
  });
  const returnMutation = useMutation({
    mutationFn: ({ id, body }: { id: number; body: Parameters<typeof postSalesReturn>[1] }) => postSalesReturn(id, body),
    onSuccess: async (result) => {
      setSuccess(`Return ${result.returnNumber} posted for ${result.returnedQuantityKg} kg; credit ${currency(result.creditAmount)}.`);
      setReturnQuantity('');
      setReturnReason('');
      await refresh();
      if (selectedInvoiceId) await client.invalidateQueries({ queryKey: ['sales', 'invoice', selectedInvoiceId] });
    },
  });

  const draftMutation = useMutation({
    mutationFn: () => selectedInvoiceId == null ? Promise.reject(new Error('No draft selected'))
      : updateSalesInvoiceDraft(selectedInvoiceId, {
          remarks: draftRemarks,
          lines: invoice?.lines.map((line) => ({
            invoiceLineId: line.id,
            ratePerKg: Number(draftInvoiceLines[line.id]?.ratePerKg ?? line.ratePerKg),
            discountAmount: Number(draftInvoiceLines[line.id]?.discountAmount ?? line.discountAmount),
          })) ?? [],
        }),
    onSuccess: async () => {
      setSuccess('Draft invoice recalculated and updated.');
      await refresh();
      if (selectedInvoiceId) await client.invalidateQueries({ queryKey: ['sales', 'invoice', selectedInvoiceId] });
    },
  });
  const finalizeMutation = useMutation({
    mutationFn: () => selectedInvoiceId == null
      ? Promise.reject(new Error('No invoice selected')) : finalizeSalesInvoice(selectedInvoiceId),
    onSuccess: async (result) => {
      setSuccess(`Invoice finalized as ${result.invoiceNumber}.`);
      await refresh();
      if (selectedInvoiceId) await client.invalidateQueries({ queryKey: ['sales', 'invoice', selectedInvoiceId] });
    },
  });
  const cancelDispatchMutation = useMutation({
    mutationFn: (dispatchId: number) => cancelSalesDispatch(dispatchId, dispatchCancelReason),
    onSuccess: async () => {
      setSuccess('Dispatch cancelled and stock restored.');
      setDispatchCancelReason('');
      await refresh();
      setSelectedInvoiceId(null);
    },
  });

  const addLine = () => setDraftLines((current) => [...current, emptyLine()]);
  const updateLine = (index: number, field: keyof DraftLine, value: string) => {
    setDraftLines((current) => current.map((line, lineIndex) => lineIndex === index
      ? { ...line, [field]: value } : line));
  };
  const submitOrder = () => {
    if (!customerId || draftLines.some((line) => !line.productId || !line.warehouseId
      || !Number.isFinite(Number(line.quantityKg)) || Number(line.quantityKg) <= 0
      || !Number.isFinite(Number(line.ratePerKg)) || Number(line.ratePerKg) < 0)) return;
    createMutation.mutate({
      customerId: Number(customerId),
      orderDate,
      deliveryDate: deliveryDate || null,
      paymentTerms,
      remarks,
      lines: draftLines.map((line) => ({
        productId: Number(line.productId),
        gradeId: line.gradeId ? Number(line.gradeId) : null,
        warehouseId: Number(line.warehouseId),
        quantityKg: Number(line.quantityKg),
        ratePerKg: Number(line.ratePerKg),
        discountAmount: Number(line.discountAmount || 0),
      })),
    });
  };

  const order = orderDetail.data;
  const dispatchLines = order?.lines.filter((line) => Number(dispatchQuantities[line.id] ?? 0) > 0) ?? [];
  const netWeight = dispatchLines.reduce((total, line) => total + Number(dispatchQuantities[line.id] ?? 0), 0);
  const submitDispatch = () => {
    if (!order || !vehicleNumber.trim() || !Number.isFinite(Number(tareWeight)) || Number(tareWeight) < 0
      || netWeight <= 0) return;
    dispatchMutation.mutate({
      id: order.id,
      body: {
        dispatchDate,
        vehicleNumber,
        driverName,
        grossWeightKg: netWeight + Number(tareWeight),
        tareWeightKg: Number(tareWeight),
        ewayBillNumber,
        remarks: '',
        lines: dispatchLines.map((line) => ({
          salesOrderLineId: line.id,
          quantityKg: Number(dispatchQuantities[line.id]),
        })),
      },
    });
  };

  const activeError = lookups.error ?? orders.error ?? invoices.error ?? dispatches.error ?? orderDetail.error ?? invoiceDetail.error
    ?? createMutation.error ?? dispatchMutation.error ?? cancelMutation.error ?? returnMutation.error
    ?? draftMutation.error ?? finalizeMutation.error ?? cancelDispatchMutation.error ?? millStateMutation.error;
  const loading = lookups.isLoading || orders.isLoading || invoices.isLoading || (canViewDispatch && dispatches.isLoading);
  const invoice = invoiceDetail.data;
  const returnLine = invoice?.lines.find((line) => line.id === Number(returnLineId));

  return (
    <Stack spacing={2.5}>
      <Box>
        <Typography variant="h4" fontWeight={750}>Sales and dispatch</Typography>
        <Typography color="text.secondary">Create sales orders, dispatch weighed stock, and review GST invoices and returns.</Typography>
      </Box>
      {success && <Alert severity="success" onClose={() => setSuccess('')}>{success}</Alert>}
      {activeError && <Alert severity="error">{errorText(activeError)}</Alert>}
      {loading ? <Box sx={{ display: 'grid', placeItems: 'center', minHeight: 180 }}><CircularProgress /></Box> : (
        <>
          {canManageMill && <Card><CardContent>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} alignItems={{ sm: 'center' }}>
                <Typography sx={{ flex: 1 }}>Mill GST state controls whether invoices use CGST/SGST or IGST.</Typography>
                <TextField select label="Mill GST state" value={lookups.data?.millStateCode ?? ''}
                  onChange={(event) => millStateMutation.mutate(event.target.value)} sx={{ minWidth: 260 }}>
                  {gstStates.map(([code, name]) => <MenuItem key={code} value={code}>{code} — {name}</MenuItem>)}
                </TextField>
              </Stack>
          </CardContent></Card>}
          {canCreateSales && <Card><CardContent>
            <Stack spacing={2}>
              <Typography variant="h6">New sales order</Typography>
              <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5}>
                <TextField select label="Customer" value={customerId} onChange={(event) => setCustomerId(event.target.value)} fullWidth>
                  {(lookups.data?.customers ?? []).map((option) => <MenuItem key={option.id} value={option.id}>{option.code} — {option.name}</MenuItem>)}
                </TextField>
                <TextField label="Order date" type="date" value={orderDate} onChange={(event) => setOrderDate(event.target.value)} InputLabelProps={{ shrink: true }} />
                <TextField label="Delivery date" type="date" value={deliveryDate} onChange={(event) => setDeliveryDate(event.target.value)} InputLabelProps={{ shrink: true }} />
                <TextField label="Payment terms" value={paymentTerms} onChange={(event) => setPaymentTerms(event.target.value)} />
              </Stack>
              {draftLines.map((line, index) => (
                <Stack key={index} direction={{ xs: 'column', lg: 'row' }} spacing={1.25}>
                  <TextField select label="Product" value={line.productId} onChange={(event) => updateLine(index, 'productId', event.target.value)} fullWidth>
                    {(lookups.data?.products ?? []).map((product) => <MenuItem key={product.id} value={product.id}>{product.code} — {product.name} (HSN {product.hsnCode})</MenuItem>)}
                  </TextField>
                  <TextField select label="Grade (optional)" value={line.gradeId} onChange={(event) => updateLine(index, 'gradeId', event.target.value)} fullWidth>
                    <MenuItem value="">No grade</MenuItem>
                    {(lookups.data?.grades ?? []).map((grade) => <MenuItem key={grade.id} value={grade.id}>{grade.name}</MenuItem>)}
                  </TextField>
                  <TextField select label="Warehouse" value={line.warehouseId} onChange={(event) => updateLine(index, 'warehouseId', event.target.value)} fullWidth>
                    {(lookups.data?.warehouses ?? []).map((warehouse) => <MenuItem key={warehouse.id} value={warehouse.id}>{warehouse.name}</MenuItem>)}
                  </TextField>
                  <TextField label="Quantity kg" type="number" value={line.quantityKg} onChange={(event) => updateLine(index, 'quantityKg', event.target.value)} />
                  <TextField label="Rate / kg" type="number" value={line.ratePerKg} onChange={(event) => updateLine(index, 'ratePerKg', event.target.value)} />
                  <TextField label="Discount" type="number" value={line.discountAmount} onChange={(event) => updateLine(index, 'discountAmount', event.target.value)} />
                  {draftLines.length > 1 && <Button color="error" onClick={() => setDraftLines((current) => current.filter((_, i) => i !== index))}>Remove</Button>}
                </Stack>
              ))}
              <TextField label="Order remarks" value={remarks} onChange={(event) => setRemarks(event.target.value)} multiline />
              <Stack direction="row" spacing={1}>
                <Button variant="outlined" onClick={addLine}>Add product</Button>
                <Button variant="contained" disabled={createMutation.isPending || !customerId} onClick={submitOrder}>Create order</Button>
              </Stack>
              <Typography variant="caption" color="text.secondary">
                Orders do not reserve or reduce stock. Tax uses the product's effective-dated TAX_RULE; no configured rule is treated as 0%.
              </Typography>
            </Stack>
          </CardContent></Card>}

          <Card><CardContent>
            <Typography variant="h6" mb={1.5}>Sales orders</Typography>
            <Table size="small"><TableHead><TableRow>
              <TableCell>Order</TableCell><TableCell>Customer</TableCell><TableCell>Date</TableCell>
              <TableCell>Status</TableCell><TableCell align="right">Order total</TableCell><TableCell>Invoices</TableCell><TableCell>Actions</TableCell>
            </TableRow></TableHead><TableBody>
              {(orders.data ?? []).map((row) => (
                <TableRow key={row.id} hover selected={selectedOrderId === row.id}>
                  <TableCell><Button onClick={() => setSelectedOrderId(row.id)}>{row.orderNumber}</Button></TableCell>
                  <TableCell>{row.customerName}</TableCell><TableCell>{row.orderDate}</TableCell>
                  <TableCell>{row.status}</TableCell><TableCell align="right">{currency(row.totalAmount)}</TableCell>
                  <TableCell>{row.invoiceCount}</TableCell>
                  <TableCell>{canCreateSales && row.status === 'OPEN' && <Button size="small" color="error" disabled={!cancelReason.trim()}
                    onClick={() => cancelMutation.mutate({ id: row.id, reason: cancelReason })}>Cancel</Button>}</TableCell>
                </TableRow>
              ))}
              {!orders.data?.length && <TableRow><TableCell colSpan={7}>No sales orders yet.</TableCell></TableRow>}
            </TableBody></Table>
            {canCreateSales && <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} mt={1.5}>
              <TextField label="Cancellation reason" value={cancelReason} onChange={(event) => setCancelReason(event.target.value)} />
            </Stack>}
          </CardContent></Card>

          {canCompleteDispatch && order && (
            <Card><CardContent>
              <Stack spacing={1.5}>
                <Typography variant="h6">Dispatch order {order.orderNumber}</Typography>
                {order.lines.map((line) => (
                  <Stack key={line.id} direction={{ xs: 'column', md: 'row' }} spacing={1.5} alignItems={{ md: 'center' }}>
                    <Typography sx={{ flex: 1 }}>{line.productName} · {line.warehouseName} · remaining {line.quantityKg - line.dispatchedQuantityKg} kg</Typography>
                    <TextField label="Dispatch kg" type="number" value={dispatchQuantities[line.id] ?? ''}
                      onChange={(event) => setDispatchQuantities((current) => ({ ...current, [line.id]: event.target.value }))} />
                  </Stack>
                ))}
                <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5}>
                  <TextField label="Dispatch date" type="date" value={dispatchDate} onChange={(event) => setDispatchDate(event.target.value)} InputLabelProps={{ shrink: true }} />
                  <TextField label="Vehicle number" value={vehicleNumber} onChange={(event) => setVehicleNumber(event.target.value)} />
                  <TextField label="Driver" value={driverName} onChange={(event) => setDriverName(event.target.value)} />
                  <TextField label="Tare kg" type="number" value={tareWeight} onChange={(event) => setTareWeight(event.target.value)} />
                  <TextField label="Gross kg" value={netWeight + (Number(tareWeight) || 0)} InputProps={{ readOnly: true }} />
                  <TextField label="E-way bill number" value={ewayBillNumber} onChange={(event) => setEwayBillNumber(event.target.value)} />
                </Stack>
                <Typography color="text.secondary">Net dispatch: {netWeight.toLocaleString('en-IN')} kg. Gross minus tare must equal dispatched quantity.</Typography>
                <Button variant="contained" disabled={dispatchMutation.isPending || !netWeight || !vehicleNumber || !tareWeight}
                  onClick={submitDispatch}>Post dispatch and create draft invoice</Button>
              </Stack>
            </CardContent></Card>
          )}

          {canViewDispatch && <Card><CardContent>
            <Typography variant="h6" mb={1.5}>Dispatch history</Typography>
            <Table size="small"><TableHead><TableRow>
              <TableCell>Dispatch</TableCell><TableCell>Date</TableCell><TableCell>Order / customer</TableCell>
              <TableCell>Vehicle</TableCell><TableCell align="right">Net kg</TableCell><TableCell>E-way bill</TableCell>
              <TableCell>Invoice</TableCell>
            </TableRow></TableHead><TableBody>
              {(dispatches.data ?? []).map((row) => <TableRow key={row.id}>
                <TableCell>{row.dispatchNumber}</TableCell><TableCell>{row.dispatchDate}</TableCell>
                <TableCell>{row.orderNumber} · {row.customerName}</TableCell><TableCell>{row.vehicleNumber}</TableCell>
                <TableCell align="right">{row.netWeightKg.toLocaleString('en-IN')}</TableCell>
                <TableCell>{row.ewayBillNumber ?? '—'}</TableCell><TableCell>{row.invoiceNumber ?? `DRAFT #${row.id}`}</TableCell>
              </TableRow>)}
              {!dispatches.data?.length && <TableRow><TableCell colSpan={7}>No dispatches yet.</TableCell></TableRow>}
            </TableBody></Table>
          </CardContent></Card>}

          <Card><CardContent>
            <Typography variant="h6" mb={1.5}>Sales invoices and returns</Typography>
            {(invoices.data ?? []).filter((row) => row.status === 'DRAFT').length > 0 && <Alert severity="warning" sx={{ mb: 1.5 }}>
              Pending drafts: {(invoices.data ?? []).filter((row) => row.status === 'DRAFT').map((row) => `DRAFT #${row.id}`).join(', ')}
            </Alert>}
            <Table size="small"><TableHead><TableRow>
              <TableCell>Invoice</TableCell><TableCell>Date</TableCell><TableCell>Customer</TableCell>
              <TableCell>Dispatch</TableCell><TableCell align="right">Total</TableCell><TableCell>Status</TableCell>
            </TableRow></TableHead><TableBody>
              {(invoices.data ?? []).map((row) => (
                <TableRow key={row.id} hover>
                  <TableCell><Button onClick={() => setSelectedInvoiceId(row.id)}>
                    {row.invoiceNumber ?? `DRAFT #${row.id}`}
                  </Button></TableCell>
                  <TableCell>{row.invoiceDate ?? '—'}</TableCell><TableCell>{row.customerName}</TableCell>
                  <TableCell>{row.dispatchNumber}</TableCell><TableCell align="right">{currency(row.totalAmount)}</TableCell>
                  <TableCell>{row.status}</TableCell>
                </TableRow>
              ))}
              {!invoices.data?.length && <TableRow><TableCell colSpan={6}>Invoices are generated when a dispatch is posted.</TableCell></TableRow>}
            </TableBody></Table>
          </CardContent></Card>
        </>
      )}
      <Dialog open={selectedInvoiceId !== null} onClose={() => setSelectedInvoiceId(null)} fullWidth maxWidth="md">
        <DialogTitle>{invoice?.status === 'DRAFT' ? `Draft invoice #${invoice.id}` : `Invoice ${invoice?.invoiceNumber ?? ''}`}</DialogTitle>
        <DialogContent>
          {invoiceDetail.isLoading ? <CircularProgress /> : invoice && (
            <Stack spacing={1.5} mt={1}>
              <Typography>{invoice.customerName} · GSTIN {invoice.customerGstin ?? 'Unregistered'} · {invoice.invoiceDate ?? 'Invoice date set at finalization'}</Typography>
              <Table size="small"><TableHead><TableRow><TableCell>Product / HSN</TableCell><TableCell>Qty kg</TableCell>
                <TableCell>Taxable</TableCell><TableCell>Tax</TableCell><TableCell>Returnable kg</TableCell></TableRow></TableHead>
                <TableBody>{invoice.lines.map((line) => <TableRow key={line.id}>
                  <TableCell>{line.productName} / {line.hsnCode}</TableCell><TableCell>{line.quantityKg}</TableCell>
                  <TableCell>{currency(line.taxableAmount)}</TableCell>
                  <TableCell>{currency(line.cgstAmount + line.sgstAmount + line.igstAmount)}</TableCell>
                  <TableCell>{line.returnableQuantityKg}</TableCell>
                </TableRow>)}</TableBody></Table>
              <Typography>CGST {currency(invoice.cgstAmount)} · SGST {currency(invoice.sgstAmount)} · IGST {currency(invoice.igstAmount)}</Typography>
              <Typography variant="h6">Invoice total: {currency(invoice.totalAmount)}</Typography>
              {invoice.status === 'DRAFT' && (
                <Stack spacing={1.5}>
                  <Alert severity="warning">DRAFT — no final invoice number or GST/report inclusion.</Alert>
                  {canCreateSales && <>
                    <TextField label="Invoice remarks" multiline minRows={2} value={draftRemarks}
                      onChange={(event) => setDraftRemarks(event.target.value)} />
                    {invoice.lines.map((line) => (
                      <Stack key={line.id} direction={{ xs: 'column', md: 'row' }} spacing={1}>
                        <Typography sx={{ flex: 1, alignSelf: 'center' }}>{line.productName} · {line.quantityKg} kg</Typography>
                        <TextField label="Rate / kg" type="number" value={draftInvoiceLines[line.id]?.ratePerKg ?? line.ratePerKg}
                          onChange={(event) => setDraftInvoiceLines((current) => ({
                            ...current, [line.id]: { ...current[line.id], ratePerKg: event.target.value },
                          }))} />
                        <TextField label="Discount" type="number" value={draftInvoiceLines[line.id]?.discountAmount ?? line.discountAmount}
                          onChange={(event) => setDraftInvoiceLines((current) => ({
                            ...current, [line.id]: { ...current[line.id], discountAmount: event.target.value },
                          }))} />
                      </Stack>
                    ))}
                    <Button variant="outlined" disabled={draftMutation.isPending} onClick={() => draftMutation.mutate()}>
                      Recalculate draft
                    </Button>
                  </>}
                  <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
                    {canFinalizeInvoice && <Button variant="contained" disabled={finalizeMutation.isPending}
                      onClick={() => finalizeMutation.mutate()}>
                      Finalize invoice
                    </Button>}
                  </Stack>
                  {canCompleteDispatch && <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
                    <TextField label="Dispatch cancellation reason" value={dispatchCancelReason}
                      onChange={(event) => setDispatchCancelReason(event.target.value)} />
                    <Button color="error" variant="outlined"
                      disabled={!dispatchCancelReason.trim() || cancelDispatchMutation.isPending}
                      onClick={() => cancelDispatchMutation.mutate(invoice.dispatchId)}>
                      Cancel dispatch
                    </Button>
                  </Stack>}
                </Stack>
              )}
              <Button variant="outlined" onClick={() => window.open(`/sales/invoices/${invoice.id}/print`, '_blank', 'noopener')}>
                Print invoice
              </Button>
              {invoice.status === 'POSTED' && <>
                <Stack direction={{ xs: 'column', md: 'row' }} spacing={1}>
                  <TextField select label="Return line" value={returnLineId} onChange={(event) => setReturnLineId(event.target.value)} fullWidth>
                    {invoice.lines.filter((line) => line.returnableQuantityKg > 0).map((line) => (
                      <MenuItem key={line.id} value={line.id}>{line.productName} — {line.returnableQuantityKg} kg available</MenuItem>
                    ))}
                  </TextField>
                  <TextField label="Return kg" type="number" value={returnQuantity} onChange={(event) => setReturnQuantity(event.target.value)} />
                </Stack>
                <TextField label="Return reason" value={returnReason} onChange={(event) => setReturnReason(event.target.value)} />
                {canReturnSales && <Button variant="outlined" disabled={!returnLine || !returnReason.trim() || !returnQuantity
                  || Number(returnQuantity) > (returnLine?.returnableQuantityKg ?? 0) || returnMutation.isPending}
                  onClick={() => invoice && returnMutation.mutate({
                    id: invoice.id,
                    body: { returnDate: today(), reason: returnReason, lines: [{ invoiceLineId: Number(returnLineId), quantityKg: Number(returnQuantity) }] },
                  })}>Post sales return</Button>}
              </>}
            </Stack>
          )}
        </DialogContent>
        <DialogActions><Button onClick={() => setSelectedInvoiceId(null)}>Close</Button></DialogActions>
      </Dialog>
    </Stack>
  );
}
