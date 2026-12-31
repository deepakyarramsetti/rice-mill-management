import { useState } from 'react';
import axios from 'axios';
import {
  Alert, Box, Button, Card, CardContent, CircularProgress, MenuItem, Stack, Table, TableBody,
  TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { usePermission } from '../auth/authStore';
import { downloadCsv, type CsvValue } from '../../utils/csv';
import {
  allocateBrokerPayment, allocateCustomerReceipt, allocateSupplierPayment,
  createBrokerPayment, createCustomerReceipt, createFinanceExpense, createSupplierPayment,
  loadBrokerPayables, loadBrokerPayments, loadCashBook, loadCustomerAgeing, loadCustomerOutstanding,
  loadCustomerReceivables, loadCustomerReceipts, loadExpenses, loadFinanceLookups, loadSupplierAgeing,
  loadGstReport, loadSupplierOutstanding, loadSupplierPayables, loadSupplierPayments,
} from './financeApi';
import type {
  AgeingSummary, CashBookEntry, DocumentBalance, ExpenseRequest, FinanceLookups, OutstandingSummary,
  PaymentRequest, PaymentSummary,
} from './financeApi';

const today = () => {
  const date = new Date();
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
};

function errorText(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) return error.response?.data?.message ?? error.message;
  return error instanceof Error ? error.message : 'The finance request failed.';
}

function currency(value: number): string {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(value);
}

type PaymentKind = 'supplier' | 'broker' | 'customer';

const paymentKinds: Array<{
  kind: PaymentKind;
  title: string;
  permission: string;
  partyLabel: string;
  dateLabel: string;
  partyKey: 'suppliers' | 'brokers' | 'customers';
  loadDocuments: (id: number) => Promise<DocumentBalance[]>;
  submit: (request: PaymentRequest) => Promise<unknown>;
  loadPayments: () => Promise<PaymentSummary[]>;
  allocate: (id: number, allocations: Array<{ documentId: number; amount: number }>) => Promise<PaymentSummary>;
}> = [
  { kind: 'supplier', title: 'Supplier payment', permission: 'SUPPLIER_PAYMENT_RECORD', partyLabel: 'Supplier',
    dateLabel: 'Payment date', partyKey: 'suppliers', loadDocuments: loadSupplierPayables, submit: createSupplierPayment,
    loadPayments: loadSupplierPayments, allocate: allocateSupplierPayment },
  { kind: 'broker', title: 'Broker commission payment', permission: 'BROKER_PAYMENT_RECORD', partyLabel: 'Broker',
    dateLabel: 'Payment date', partyKey: 'brokers', loadDocuments: loadBrokerPayables, submit: createBrokerPayment,
    loadPayments: loadBrokerPayments, allocate: allocateBrokerPayment },
  { kind: 'customer', title: 'Customer receipt', permission: 'CUSTOMER_RECEIPT_RECORD', partyLabel: 'Customer',
    dateLabel: 'Receipt date', partyKey: 'customers', loadDocuments: loadCustomerReceivables, submit: createCustomerReceipt,
    loadPayments: loadCustomerReceipts, allocate: allocateCustomerReceipt },
];

function PaymentForm({ config, lookups, onSaved }: {
  config: typeof paymentKinds[number];
  lookups: FinanceLookups;
  onSaved: (message: string) => void;
}) {
  const client = useQueryClient();
  const parties = lookups[config.partyKey];
  const [partyId, setPartyId] = useState('');
  const [date, setDate] = useState(today());
  const [amount, setAmount] = useState('');
  const [paymentMode, setPaymentMode] = useState('CASH');
  const [referenceNumber, setReferenceNumber] = useState('');
  const [remarks, setRemarks] = useState('');
  const [documentId, setDocumentId] = useState('');
  const [allocationAmount, setAllocationAmount] = useState('');
  const [validationError, setValidationError] = useState('');
  const documents = useQuery({
    queryKey: ['finance', config.kind, 'documents', partyId],
    queryFn: () => config.loadDocuments(Number(partyId)),
    enabled: Boolean(partyId),
  });
  const mutation = useMutation({
    mutationFn: config.submit,
    onSuccess: async () => {
      onSaved(`${config.title} recorded.`);
      setAmount('');
      setDocumentId('');
      setAllocationAmount('');
      setReferenceNumber('');
      setRemarks('');
      await client.invalidateQueries({ queryKey: ['finance'] });
    },
  });
  const selectedDocument = documents.data?.find((document) => String(document.id) === documentId);

  const submit = () => {
    setValidationError('');
    const parsedAmount = Number(amount);
    const parsedAllocation = Number(allocationAmount);
    const allocations = documentId && parsedAllocation > 0
      ? [{ documentId: Number(documentId), amount: parsedAllocation }]
      : [];
    if (!partyId || !date || !Number.isFinite(parsedAmount) || parsedAmount <= 0
        || (documentId && (!Number.isFinite(parsedAllocation) || parsedAllocation <= 0
          || parsedAllocation > parsedAmount || parsedAllocation > (selectedDocument?.outstandingAmount ?? 0)))) {
      setValidationError('Select a party and date, enter a positive amount, and keep any allocation within the payment and document balances.');
      return;
    }
    mutation.mutate({
      partyId: Number(partyId), date, amount: parsedAmount, paymentMode, referenceNumber, remarks, allocations,
    });
  };

  return (
    <Card>
      <CardContent>
        <Typography variant="h6" fontWeight={700} mb={2}>{config.title}</Typography>
        <Stack spacing={2}>
          <TextField select label={config.partyLabel} value={partyId} onChange={(event) => {
            setValidationError('');
            setPartyId(event.target.value);
            setDocumentId('');
            setAllocationAmount('');
          }} required>
            {parties.map((party) => <MenuItem key={party.id} value={party.id}>{party.code} - {party.name}</MenuItem>)}
          </TextField>
          <TextField label={config.dateLabel} type="date" value={date} onChange={(event) => {
            setValidationError('');
            setDate(event.target.value);
          }}
            InputLabelProps={{ shrink: true }} required />
          <TextField label="Amount (INR)" type="number" value={amount} onChange={(event) => {
            setValidationError('');
            setAmount(event.target.value);
          }}
            inputProps={{ min: 0.0001, step: 0.0001 }} required />
          <TextField select label="Payment mode" value={paymentMode} onChange={(event) => setPaymentMode(event.target.value)}>
            {lookups.paymentModes.map((mode) => <MenuItem key={mode} value={mode}>{mode.replaceAll('_', ' ')}</MenuItem>)}
          </TextField>
          {partyId && (
            <TextField select label={config.kind === 'customer' ? 'Allocate to invoice (optional)' : 'Allocate to document (optional)'}
              value={documentId} onChange={(event) => {
                setDocumentId(event.target.value);
                const document = documents.data?.find((row) => String(row.id) === event.target.value);
                setAllocationAmount(document ? Math.min(Number(amount) || 0, document.outstandingAmount).toString() : '');
              }}>
              <MenuItem value="">Keep unallocated as advance</MenuItem>
              {(documents.data ?? []).map((document) => (
                <MenuItem key={document.id} value={document.id}>
                  {document.documentNumber} · due {currency(document.outstandingAmount)}
                </MenuItem>
              ))}
            </TextField>
          )}
          {documents.isError && <Alert severity="error">{errorText(documents.error)}</Alert>}
          {documentId && (
            <TextField label="Amount to allocate" type="number" value={allocationAmount}
              onChange={(event) => setAllocationAmount(event.target.value)}
              helperText={`Maximum ${currency(Math.min(Number(amount) || 0, selectedDocument?.outstandingAmount ?? 0))}`}
              inputProps={{ min: 0.0001, step: 0.0001 }} />
          )}
          <TextField label="Reference number" value={referenceNumber} onChange={(event) => setReferenceNumber(event.target.value)} />
          <TextField label="Remarks" value={remarks} onChange={(event) => setRemarks(event.target.value)} multiline minRows={2} />
          {validationError && <Alert severity="error">{validationError}</Alert>}
          {mutation.isError && <Alert severity="error">{errorText(mutation.error)}</Alert>}
          <Button variant="contained" onClick={submit} disabled={mutation.isPending || !partyId}>
            {mutation.isPending ? 'Saving…' : `Record ${config.kind === 'customer' ? 'receipt' : 'payment'}`}
          </Button>
        </Stack>
      </CardContent>
    </Card>
  );
}

function AdvanceAllocationForm({ config, onSaved }: {
  config: typeof paymentKinds[number];
  onSaved: (message: string) => void;
}) {
  const client = useQueryClient();
  const payments = useQuery({
    queryKey: ['finance', config.kind, 'payments'],
    queryFn: config.loadPayments,
  });
  const [paymentId, setPaymentId] = useState('');
  const [documentId, setDocumentId] = useState('');
  const [amount, setAmount] = useState('');
  const payment = payments.data?.find((row) => String(row.id) === paymentId);
  const documents = useQuery({
    queryKey: ['finance', config.kind, 'documents', payment?.partyId],
    queryFn: () => config.loadDocuments(payment!.partyId),
    enabled: payment !== undefined,
  });
  const mutation = useMutation({
    mutationFn: () => config.allocate(Number(paymentId), [{ documentId: Number(documentId), amount: Number(amount) }]),
    onSuccess: async () => {
      onSaved(`${config.title} advance allocated.`);
      setPaymentId('');
      setDocumentId('');
      setAmount('');
      await client.invalidateQueries({ queryKey: ['finance'] });
    },
  });
  const selectedDocument = documents.data?.find((row) => String(row.id) === documentId);
  return (
    <Card>
      <CardContent>
        <Typography variant="h6" fontWeight={700} mb={2}>Allocate an existing advance</Typography>
        <Stack spacing={2}>
          <TextField select label={config.kind === 'customer' ? 'Unallocated receipt' : 'Unallocated payment'}
            value={paymentId} onChange={(event) => {
              setPaymentId(event.target.value);
              setDocumentId('');
              setAmount('');
            }}>
            <MenuItem value="">Select a record</MenuItem>
            {(payments.data ?? []).filter((row) => row.unallocatedAmount > 0).map((row) => (
              <MenuItem key={row.id} value={row.id}>
                {row.paymentNumber} · {row.partyName} · advance {currency(row.unallocatedAmount)}
              </MenuItem>
            ))}
          </TextField>
          {payment && (
            <TextField select label={config.kind === 'customer' ? 'Invoice' : 'Outstanding document'}
              value={documentId} onChange={(event) => {
                setDocumentId(event.target.value);
                const document = documents.data?.find((row) => String(row.id) === event.target.value);
                setAmount(document ? Math.min(payment.unallocatedAmount, document.outstandingAmount).toString() : '');
              }}>
              <MenuItem value="">Select a document</MenuItem>
              {(documents.data ?? []).map((document) => (
                <MenuItem key={document.id} value={document.id}>
                  {document.documentNumber} · due {currency(document.outstandingAmount)}
                </MenuItem>
              ))}
            </TextField>
          )}
          {documents.isError && <Alert severity="error">{errorText(documents.error)}</Alert>}
          {documentId && payment && (
            <TextField label="Amount to allocate" type="number" value={amount}
              onChange={(event) => setAmount(event.target.value)}
              helperText={`Maximum ${currency(Math.min(payment.unallocatedAmount, selectedDocument?.outstandingAmount ?? 0))}`}
              inputProps={{ min: 0.0001, step: 0.0001 }} />
          )}
          {payments.isError && <Alert severity="error">{errorText(payments.error)}</Alert>}
          {mutation.isError && <Alert severity="error">{errorText(mutation.error)}</Alert>}
          <Button variant="contained" disabled={mutation.isPending || !payment || !selectedDocument
            || Number(amount) <= 0 || Number(amount) > payment.unallocatedAmount
            || Number(amount) > selectedDocument.outstandingAmount}
            onClick={() => mutation.mutate()}>
            {mutation.isPending ? 'Saving…' : 'Allocate advance'}
          </Button>
        </Stack>
      </CardContent>
    </Card>
  );
}

function useFinanceLookupData() {
  const query = useQuery({ queryKey: ['finance', 'lookups'], queryFn: loadFinanceLookups });
  return query;
}

function ExpenseForm({ lookups, onSaved }: {
  lookups: FinanceLookups;
  onSaved: (message: string) => void;
}) {
  const client = useQueryClient();
  const [date, setDate] = useState(today());
  const [category, setCategory] = useState(lookups.expenseCategories[0] ?? '');
  const [amount, setAmount] = useState('');
  const [paymentMode, setPaymentMode] = useState('CASH');
  const [vendor, setVendor] = useState('');
  const [description, setDescription] = useState('');
  const [remarks, setRemarks] = useState('');
  const [productionBatchId, setProductionBatchId] = useState('');
  const [validationError, setValidationError] = useState('');
  const mutation = useMutation({
    mutationFn: createFinanceExpense,
    onSuccess: async () => {
      onSaved('Expense recorded.');
      setAmount('');
      setVendor('');
      setDescription('');
      setRemarks('');
      setProductionBatchId('');
      await client.invalidateQueries({ queryKey: ['finance'] });
    },
  });
  const submit = () => {
    setValidationError('');
    const parsedAmount = Number(amount);
    const parsedBatchId = productionBatchId ? Number(productionBatchId) : null;
    if (!date || !category || !Number.isFinite(parsedAmount) || parsedAmount <= 0 || !description.trim()
        || (parsedBatchId !== null && (!Number.isInteger(parsedBatchId) || parsedBatchId <= 0))) {
      setValidationError('Select a date and category, enter a positive amount and description, and choose a valid batch if applicable.');
      return;
    }
    mutation.mutate({
      expenseDate: date, category, amount: parsedAmount, paymentMode, vendor, description, remarks,
      productionBatchId: parsedBatchId,
    } satisfies ExpenseRequest);
  };
  return (
    <Card>
      <CardContent>
        <Typography variant="h6" fontWeight={700} mb={2}>Operating expense</Typography>
        <Stack spacing={2}>
          <TextField label="Expense date" type="date" value={date} onChange={(event) => setDate(event.target.value)}
            InputLabelProps={{ shrink: true }} required />
          <TextField select label="Category" value={category} onChange={(event) => setCategory(event.target.value)}>
            {lookups.expenseCategories.map((item) => <MenuItem key={item} value={item}>{item.replaceAll('_', ' ')}</MenuItem>)}
          </TextField>
          <TextField label="Amount (INR)" type="number" value={amount} onChange={(event) => setAmount(event.target.value)}
            inputProps={{ min: 0.0001, step: 0.0001 }} required />
          <TextField select label="Payment mode" value={paymentMode} onChange={(event) => setPaymentMode(event.target.value)}>
            {lookups.paymentModes.map((mode) => <MenuItem key={mode} value={mode}>{mode.replaceAll('_', ' ')}</MenuItem>)}
          </TextField>
          <TextField label="Vendor / payee" value={vendor} onChange={(event) => setVendor(event.target.value)} />
          <TextField label="Description" value={description} onChange={(event) => setDescription(event.target.value)} required />
          <TextField select label="Production batch (optional)" value={productionBatchId}
            onChange={(event) => setProductionBatchId(event.target.value)}>
            <MenuItem value="">No batch allocation</MenuItem>
            {lookups.inProgressBatches.map((batch) => (
              <MenuItem key={batch.id} value={batch.id}>{batch.batchNumber}</MenuItem>
            ))}
          </TextField>
          <TextField label="Remarks" value={remarks} onChange={(event) => setRemarks(event.target.value)} multiline minRows={2} />
          {validationError && <Alert severity="error">{validationError}</Alert>}
          {mutation.isError && <Alert severity="error">{errorText(mutation.error)}</Alert>}
          <Button variant="contained" onClick={submit} disabled={mutation.isPending}>
            {mutation.isPending ? 'Saving…' : 'Record expense'}
          </Button>
        </Stack>
      </CardContent>
    </Card>
  );
}

function SimpleTable<T extends object>({ title, rows, columns, actions }: {
  title: string;
  rows: T[] | undefined;
  columns: Array<{ label: string; render: (row: T) => React.ReactNode }>;
  actions?: React.ReactNode;
}) {
  return (
    <Card>
      <CardContent>
        <Stack direction="row" justifyContent="space-between" alignItems="center" mb={2}>
          <Typography variant="h6" fontWeight={700}>{title}</Typography>
          {actions}
        </Stack>
        {rows === undefined ? <CircularProgress size={24} aria-label={`Loading ${title}`} /> : (
          <Box sx={{ overflowX: 'auto' }}>
            <Table size="small">
              <TableHead><TableRow>{columns.map((column) => <TableCell key={column.label}>{column.label}</TableCell>)}</TableRow></TableHead>
              <TableBody>{rows.length === 0 ? (
                <TableRow><TableCell colSpan={columns.length}>No records found.</TableCell></TableRow>
              ) : rows.map((row, index) => (
                <TableRow key={`${title}-${index}`}>{columns.map((column) => (
                  <TableCell key={column.label}>{column.render(row)}</TableCell>
                ))}</TableRow>
              ))}</TableBody>
            </Table>
          </Box>
        )}
      </CardContent>
    </Card>
  );
}

function CsvExportButton<T>({ filename, headers, rows, values }: {
  filename: string;
  headers: string[];
  rows: T[] | undefined;
  values: (row: T) => CsvValue[];
}) {
  return (
    <Button size="small" variant="outlined" disabled={!rows}
      onClick={() => downloadCsv(filename, headers, (rows ?? []).map(values))}>
      Export CSV
    </Button>
  );
}

function FinanceReports() {
  const [fromDate, setFromDate] = useState(() => `${today().slice(0, 7)}-01`);
  const [toDate, setToDate] = useState(today());
  const validDateRange = Boolean(fromDate && toDate && fromDate <= toDate);
  const reportFilter = { fromDate, toDate, limit: 1000 };
  const supplierOutstanding = useQuery({ queryKey: ['finance', 'supplier-outstanding'], queryFn: loadSupplierOutstanding });
  const customerOutstanding = useQuery({ queryKey: ['finance', 'customer-outstanding'], queryFn: loadCustomerOutstanding });
  const supplierAgeing = useQuery({
    queryKey: ['finance', 'supplier-ageing', toDate], queryFn: () => loadSupplierAgeing(toDate), enabled: validDateRange,
  });
  const customerAgeing = useQuery({
    queryKey: ['finance', 'customer-ageing', toDate], queryFn: () => loadCustomerAgeing(toDate), enabled: validDateRange,
  });
  const supplierPayments = useQuery({
    queryKey: ['finance', 'supplier-payments', fromDate, toDate],
    queryFn: () => loadSupplierPayments(reportFilter), enabled: validDateRange,
  });
  const brokerPayments = useQuery({
    queryKey: ['finance', 'broker-payments', fromDate, toDate],
    queryFn: () => loadBrokerPayments(reportFilter), enabled: validDateRange,
  });
  const customerReceipts = useQuery({
    queryKey: ['finance', 'customer-receipts', fromDate, toDate],
    queryFn: () => loadCustomerReceipts(reportFilter), enabled: validDateRange,
  });
  const expenses = useQuery({
    queryKey: ['finance', 'expenses', fromDate, toDate],
    queryFn: () => loadExpenses(reportFilter), enabled: validDateRange,
  });
  const cashBook = useQuery({
    queryKey: ['finance', 'cash-book', fromDate, toDate],
    queryFn: () => loadCashBook(fromDate, toDate),
    enabled: validDateRange,
  });
  const gstReport = useQuery({
    queryKey: ['finance', 'gst-report', fromDate, toDate],
    queryFn: () => loadGstReport(fromDate, toDate),
    enabled: validDateRange,
  });
  const cashOutflow = cashBook.data?.reduce((total, row) => total + row.debit, 0) ?? 0;
  const cashInflow = cashBook.data?.reduce((total, row) => total + row.credit, 0) ?? 0;
  const totalExpenses = expenses.data?.reduce((total, row) => total + row.amount, 0) ?? 0;
  const reports = [supplierOutstanding, customerOutstanding, supplierAgeing, customerAgeing, supplierPayments,
    brokerPayments, customerReceipts, expenses, cashBook, gstReport];
  const resultCapReached = [supplierPayments.data, brokerPayments.data, customerReceipts.data, expenses.data, cashBook.data]
    .some((rows) => rows?.length === 1000) || (gstReport.data?.lineCount ?? 0) > (gstReport.data?.lines.length ?? 0);
  return (
    <Stack spacing={2}>
      <Typography variant="h5" fontWeight={700}>Finance reports & exports</Typography>
      {reports.some((query) => query.isError) && (
        <Alert severity="error">
          One or more finance reports could not be loaded. {errorText(reports.find((query) => query.isError)?.error)}
        </Alert>
      )}
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
        <TextField label="Report from" type="date" value={fromDate} onChange={(event) => setFromDate(event.target.value)}
          InputLabelProps={{ shrink: true }} />
        <TextField label="Report to / ageing as of" type="date" value={toDate} onChange={(event) => setToDate(event.target.value)}
          InputLabelProps={{ shrink: true }} />
      </Stack>
      {fromDate > toDate && <Alert severity="error">Start date must not be after end date.</Alert>}
      <Typography variant="body2" color="text.secondary">
        Transaction reports include up to 1,000 records per report for the selected date range. Outstanding balances are current; ageing is calculated as of the selected end date.
      </Typography>
      {resultCapReached && (
        <Alert severity="warning">At least one report reached the 1,000-record limit. Narrow the date range before exporting to avoid omitting matching records.</Alert>
      )}
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, minmax(0, 1fr))' }, gap: 2 }}>
        <Card><CardContent><Typography color="text.secondary">Cash outflow</Typography>
          <Typography variant="h5" fontWeight={700}>{!validDateRange ? '—' : cashBook.isPending ? 'Loading…' : currency(cashOutflow)}</Typography></CardContent></Card>
        <Card><CardContent><Typography color="text.secondary">Cash inflow</Typography>
          <Typography variant="h5" fontWeight={700}>{!validDateRange ? '—' : cashBook.isPending ? 'Loading…' : currency(cashInflow)}</Typography></CardContent></Card>
        <Card><CardContent><Typography color="text.secondary">Operating expenses</Typography>
          <Typography variant="h5" fontWeight={700}>{!validDateRange ? '—' : expenses.isPending ? 'Loading…' : currency(totalExpenses)}</Typography></CardContent></Card>
      </Box>
      <SimpleTable title="Cash / bank book" rows={cashBook.data} columns={[
        { label: 'Date', render: (row: CashBookEntry) => row.entryDate },
        { label: 'Type', render: (row: CashBookEntry) => row.entryType.replaceAll('_', ' ') },
        { label: 'Reference', render: (row: CashBookEntry) => row.reference },
        { label: 'Party / payee', render: (row: CashBookEntry) => row.partyName },
        { label: 'Mode', render: (row: CashBookEntry) => row.paymentMode.replaceAll('_', ' ') },
        { label: 'Debit', render: (row: CashBookEntry) => currency(row.debit) },
        { label: 'Credit', render: (row: CashBookEntry) => currency(row.credit) },
      ]} actions={<CsvExportButton filename={`cash-book-${fromDate}-to-${toDate}.csv`}
        headers={['Date', 'Type', 'Reference', 'Party / payee', 'Mode', 'Debit', 'Credit']}
        rows={cashBook.data} values={(row) => [
          row.entryDate, row.entryType, row.reference, row.partyName, row.paymentMode, row.debit, row.credit,
        ]} />} />
      <Card>
        <CardContent>
          <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ xs: 'flex-start', sm: 'center' }} spacing={1} mb={2}>
            <Box>
              <Typography variant="h6" fontWeight={700}>GST outward supplies & sales returns</Typography>
              <Typography variant="body2" color="text.secondary">
                Posted invoice lines and sales-return tax credits dated in the selected period. Preparation aid only; verify before statutory filing.
              </Typography>
            </Box>
            <CsvExportButton filename={`gst-outward-supplies-${fromDate}-to-${toDate}.csv`}
              headers={['Document type', 'Document number', 'Invoice reference', 'Date', 'Customer', 'GSTIN',
                'Supply type', 'Place of supply state', 'HSN', 'Quantity kg', 'Tax rate %', 'Taxable amount', 'CGST', 'SGST', 'IGST', 'Total']}
              rows={gstReport.data?.lines} values={(row) => [
                row.documentType, row.documentNumber, row.invoiceNumber, row.documentDate, row.customerName,
                row.customerGstin, row.supplyType, row.placeOfSupplyStateCode, row.hsnCode, row.quantityKg, row.taxRate,
                row.taxableAmount, row.cgstAmount, row.sgstAmount, row.igstAmount, row.totalAmount,
              ]} />
          </Stack>
          {!validDateRange ? <Alert severity="info">Select a valid report date range to view GST details.</Alert>
            : gstReport.isPending ? <CircularProgress size={24} aria-label="Loading GST report" />
              : gstReport.isError ? <Alert severity="error">{errorText(gstReport.error)}</Alert>
                : (
                  <>
                    {gstReport.data.lineCount > gstReport.data.lines.length && (
                      <Alert severity="warning" sx={{ mb: 2 }}>
                        This report has {gstReport.data.lineCount} lines; only the first {gstReport.data.lines.length} are available for export. Narrow the date range.
                      </Alert>
                    )}
                    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, minmax(0, 1fr))' }, gap: 2, mb: 2 }}>
                      <Card variant="outlined"><CardContent><Typography color="text.secondary">Net taxable value</Typography>
                        <Typography fontWeight={700}>{currency(gstReport.data.taxableAmount)}</Typography></CardContent></Card>
                      <Card variant="outlined"><CardContent><Typography color="text.secondary">Net GST</Typography>
                        <Typography fontWeight={700}>{currency(gstReport.data.cgstAmount + gstReport.data.sgstAmount + gstReport.data.igstAmount)}</Typography></CardContent></Card>
                      <Card variant="outlined"><CardContent><Typography color="text.secondary">Net document value</Typography>
                        <Typography fontWeight={700}>{currency(gstReport.data.totalAmount)}</Typography></CardContent></Card>
                    </Box>
                    <Box sx={{ overflowX: 'auto' }}>
                      <Table size="small">
                        <TableHead><TableRow>{['Type', 'Document', 'Invoice ref.', 'Date', 'Customer', 'GSTIN / supply state',
                          'B2B/B2C', 'HSN', 'Qty kg', 'Rate', 'Taxable', 'CGST', 'SGST', 'IGST', 'Total'].map((label) => (
                          <TableCell key={label}>{label}</TableCell>
                        ))}</TableRow></TableHead>
                        <TableBody>{gstReport.data.lines.length === 0 ? (
                          <TableRow><TableCell colSpan={15}>No posted invoices or sales returns in this period.</TableCell></TableRow>
                        ) : gstReport.data.lines.map((row, index) => (
                          <TableRow key={`${row.documentType}-${row.documentNumber}-${row.hsnCode}-${index}`}>
                            <TableCell>{row.documentType.replace('_', ' ')}</TableCell>
                            <TableCell>{row.documentNumber}</TableCell>
                            <TableCell>{row.invoiceNumber ?? '—'}</TableCell>
                            <TableCell>{row.documentDate}</TableCell>
                            <TableCell>{row.customerName}</TableCell>
                            <TableCell>{[row.customerGstin, row.placeOfSupplyStateCode].filter(Boolean).join(' / ') || '—'}</TableCell>
                            <TableCell>{row.supplyType}</TableCell>
                            <TableCell>{row.hsnCode}</TableCell>
                            <TableCell>{row.quantityKg}</TableCell>
                            <TableCell>{row.taxRate}%</TableCell>
                            <TableCell>{currency(row.taxableAmount)}</TableCell>
                            <TableCell>{currency(row.cgstAmount)}</TableCell>
                            <TableCell>{currency(row.sgstAmount)}</TableCell>
                            <TableCell>{currency(row.igstAmount)}</TableCell>
                            <TableCell>{currency(row.totalAmount)}</TableCell>
                          </TableRow>
                        ))}</TableBody>
                      </Table>
                    </Box>
                  </>
                )}
        </CardContent>
      </Card>
      <SimpleTable title="Supplier outstanding" rows={supplierOutstanding.data} columns={[
        { label: 'Code', render: (row: OutstandingSummary) => row.code },
        { label: 'Supplier', render: (row: OutstandingSummary) => row.name },
        { label: 'Balance', render: (row: OutstandingSummary) => currency(row.balance) },
      ]} actions={<CsvExportButton filename="supplier-outstanding.csv" headers={['Code', 'Supplier', 'Balance']}
        rows={supplierOutstanding.data} values={(row) => [row.code, row.name, row.balance]} />} />
      <SimpleTable title="Customer outstanding" rows={customerOutstanding.data} columns={[
        { label: 'Code', render: (row: OutstandingSummary) => row.code },
        { label: 'Customer', render: (row: OutstandingSummary) => row.name },
        { label: 'Balance', render: (row: OutstandingSummary) => currency(row.balance) },
      ]} actions={<CsvExportButton filename="customer-outstanding.csv" headers={['Code', 'Customer', 'Balance']}
        rows={customerOutstanding.data} values={(row) => [row.code, row.name, row.balance]} />} />
      <AgeingTable title="Supplier ageing" rows={supplierAgeing.data} filename={`supplier-ageing-${toDate}.csv`} />
      <AgeingTable title="Customer ageing" rows={customerAgeing.data} filename={`customer-ageing-${toDate}.csv`} />
      <PaymentTable title="Supplier payments" rows={supplierPayments.data} filename={`supplier-payments-${fromDate}-to-${toDate}.csv`} />
      <PaymentTable title="Broker payments" rows={brokerPayments.data} filename={`broker-payments-${fromDate}-to-${toDate}.csv`} />
      <PaymentTable title="Customer receipts" rows={customerReceipts.data} filename={`customer-receipts-${fromDate}-to-${toDate}.csv`} />
      <SimpleTable title="Operating expenses" rows={expenses.data} columns={[
        { label: 'Date', render: (row) => row.expenseDate },
        { label: 'Number', render: (row) => row.expenseNumber },
        { label: 'Category', render: (row) => row.category.replaceAll('_', ' ') },
        { label: 'Description', render: (row) => row.description },
        { label: 'Amount', render: (row) => currency(row.amount) },
        { label: 'Payment mode', render: (row) => row.paymentMode.replaceAll('_', ' ') },
      ]} actions={<CsvExportButton filename={`expenses-${fromDate}-to-${toDate}.csv`}
        headers={['Date', 'Number', 'Category', 'Amount', 'Payment mode', 'Vendor', 'Description', 'Batch']}
        rows={expenses.data} values={(row) => [
          row.expenseDate, row.expenseNumber, row.category, row.amount, row.paymentMode,
          row.vendor, row.description, row.productionBatchNumber,
        ]} />} />
    </Stack>
  );
}

function PaymentTable({ title, rows, filename }: { title: string; rows: PaymentSummary[] | undefined; filename: string }) {
  return <SimpleTable title={title} rows={rows} columns={[
    { label: 'Date', render: (row) => row.paymentDate },
    { label: 'Number', render: (row) => row.paymentNumber },
    { label: 'Party', render: (row) => row.partyName },
    { label: 'Amount', render: (row) => currency(row.amount) },
    { label: 'Allocated', render: (row) => currency(row.allocatedAmount) },
    { label: 'Advance', render: (row) => currency(row.unallocatedAmount) },
    { label: 'Mode', render: (row) => row.paymentMode.replaceAll('_', ' ') },
  ]} actions={<CsvExportButton filename={filename}
    headers={['Date', 'Number', 'Party', 'Amount', 'Allocated', 'Advance', 'Mode', 'Reference']}
    rows={rows} values={(row) => [
      row.paymentDate, row.paymentNumber, row.partyName, row.amount, row.allocatedAmount,
      row.unallocatedAmount, row.paymentMode, row.referenceNumber,
    ]} />} />;
}

function AgeingTable({ title, rows, filename }: { title: string; rows: AgeingSummary[] | undefined; filename: string }) {
  return <SimpleTable title={title} rows={rows} columns={[
    { label: 'Code', render: (row) => row.code },
    { label: 'Party', render: (row) => row.name },
    { label: '0-30 days', render: (row) => currency(row.days0To30) },
    { label: '31-60 days', render: (row) => currency(row.days31To60) },
    { label: '61-90 days', render: (row) => currency(row.days61To90) },
    { label: '90+ days', render: (row) => currency(row.days90Plus) },
  ]} actions={<CsvExportButton filename={filename}
    headers={['Code', 'Party', '0-30 days', '31-60 days', '61-90 days', '90+ days']}
    rows={rows} values={(row) => [
      row.code, row.name, row.days0To30, row.days31To60, row.days61To90, row.days90Plus,
    ]} />} />;
}

export default function FinancePage() {
  const canRecordSupplier = usePermission('SUPPLIER_PAYMENT_RECORD');
  const canRecordBroker = usePermission('BROKER_PAYMENT_RECORD');
  const canReceiveCustomer = usePermission('CUSTOMER_RECEIPT_RECORD');
  const canManageExpenses = usePermission('EXPENSE_MANAGE');
  const canViewReports = usePermission('REPORT_VIEW_FINANCIAL');
  const lookups = useFinanceLookupData();
  const [success, setSuccess] = useState('');

  if (lookups.isPending) return <Box sx={{ display: 'grid', placeItems: 'center', minHeight: 240 }}><CircularProgress /></Box>;
  if (lookups.isError) return <Alert severity="error">{errorText(lookups.error)}</Alert>;
  const canRecordPayments = canRecordSupplier || canRecordBroker || canReceiveCustomer;

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={750}>Payments & finance</Typography>
        <Typography color="text.secondary">Record settlements, operating costs, and review balances.</Typography>
      </Box>
      {success && <Alert severity="success" onClose={() => setSuccess('')}>{success}</Alert>}
      {canRecordPayments && (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: 'repeat(2, minmax(0, 1fr))' }, gap: 2 }}>
          {canRecordSupplier && <>
            <PaymentForm config={paymentKinds[0]} lookups={lookups.data} onSaved={setSuccess} />
            <AdvanceAllocationForm config={paymentKinds[0]} onSaved={setSuccess} />
          </>}
          {canRecordBroker && <>
            <PaymentForm config={paymentKinds[1]} lookups={lookups.data} onSaved={setSuccess} />
            <AdvanceAllocationForm config={paymentKinds[1]} onSaved={setSuccess} />
          </>}
          {canReceiveCustomer && <>
            <PaymentForm config={paymentKinds[2]} lookups={lookups.data} onSaved={setSuccess} />
            <AdvanceAllocationForm config={paymentKinds[2]} onSaved={setSuccess} />
          </>}
        </Box>
      )}
      {canManageExpenses && <ExpenseForm lookups={lookups.data} onSaved={setSuccess} />}
      {canViewReports && <FinanceReports />}
      {!canRecordPayments && !canManageExpenses && !canViewReports && (
        <Alert severity="error">You do not have permission to access finance workflows.</Alert>
      )}
    </Stack>
  );
}
