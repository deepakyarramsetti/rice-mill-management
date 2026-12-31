import { useEffect, useMemo, useState } from 'react';
import axios from 'axios';
import {
  Alert, Box, Button, Card, CardContent, Checkbox, Chip, CircularProgress, Dialog, DialogActions,
  DialogContent, DialogTitle, Divider, FormControl, FormControlLabel, InputLabel, MenuItem, Select,
  Stack, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import AddRounded from '@mui/icons-material/AddRounded';
import PrintRounded from '@mui/icons-material/PrintRounded';
import RefreshRounded from '@mui/icons-material/RefreshRounded';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { usePermission } from '../auth/authStore';
import {
  createPurchase, createQualityRule, deactivateQualityRule, fetchPaddyStock, fetchPurchase, fetchPurchaseLookups,
  fetchPaddyStockTransactions, fetchPurchases, fetchQualityReport, fetchQualityRules, fetchWeighbridge,
  fetchBrokerCommissions, modifyWeighment, transitionPurchase, updatePurchase,
} from './purchaseApi';
import type {
  BrokerCommissionRow, MasterLookup, PurchaseDetail, PurchaseDraft, WeighbridgeRow, Weighment,
} from './purchaseApi';
import PurchasePrintView from './PurchasePrintView';

type WorkflowAction = 'arrive' | 'weighments' | 'quality-inspections' | 'accept' | 'reject' | 'unload' | 'complete' | 'cancel';
type PurchaseTab = 'purchases' | 'weighbridge' | 'stock' | 'quality' | 'commissions';
type PrintJob = { purchase: PurchaseDetail; mode: 'receipt' | 'weighment'; weighment?: Weighment };
interface PurchaseLineForm {
  varietyId: string;
  expectedQuantityKg: string;
  rate: string;
  rateUnit: string;
  bagWeightKg: string;
  bagCount: string;
  rateConfirmed: boolean;
}
interface DraftForm {
  purchaseDate: string; supplierId: string; brokerId: string; vehicleNumber: string;
  driverName: string; driverMobile: string; remarks: string; chargeCodes: string[]; items: PurchaseLineForm[];
  chargeValues: Record<string, { rate: string; confirmed: boolean; reason: string }>;
}
interface ActionForm {
  weightKg: string; weightType: string; remarks: string; moisturePercent: string;
  foreignMaterialPercent: string; damagedGrainPercent: string; gradeId: string;
  warehouseId: string; lineWeightsKg: Record<number, string>;
  reason: string;
  overrideRateDeductionPerKg: string;
  overrideWeightDeductionPercent: string;
  overrideReason: string;
}
interface RuleForm {
  code: string; name: string; metric: string; minimumValue: string; maximumValue: string;
  effectType: string; effectValue: string;
}

const emptyLine = (): PurchaseLineForm => ({
  varietyId: '', expectedQuantityKg: '', rate: '', rateUnit: 'PER_QUINTAL', bagWeightKg: '', bagCount: '',
  rateConfirmed: false,
});
const emptyDraft = (): DraftForm => ({
  purchaseDate: new Date().toISOString().slice(0, 10), supplierId: '', brokerId: '', vehicleNumber: '',
  driverName: '', driverMobile: '', remarks: '', chargeCodes: [], items: [emptyLine()],
  chargeValues: {},
});
const emptyAction = (): ActionForm => ({
  weightKg: '', weightType: 'LOADED', remarks: '', moisturePercent: '', foreignMaterialPercent: '',
  damagedGrainPercent: '', gradeId: '', warehouseId: '',
  lineWeightsKg: {}, reason: '',
  overrideRateDeductionPerKg: '', overrideWeightDeductionPercent: '', overrideReason: '',
});
const emptyRule = (): RuleForm => ({
  code: '', name: '', metric: 'MOISTURE', minimumValue: '', maximumValue: '',
  effectType: 'RATE_PER_KG', effectValue: '',
});
const money = (value: number | null | undefined) => value == null
  ? '—' : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 }).format(value);
const quantity = (value: number | null | undefined) => value == null
  ? '—' : `${new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 }).format(value)} kg`;
const weighmentQuantity = (value: number | null | undefined) => value == null
  ? '—' : `${new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 }).format(value)} kg · `
    + `${new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 }).format(value / 100)} q · `
    + `${new Intl.NumberFormat('en-IN', { maximumFractionDigits: 3 }).format(value / 1000)} t`;
const commissionBase = (basis: string | null | undefined, value: number | null | undefined) => value == null
  ? '—' : basis === 'PERCENTAGE' ? money(value)
    : basis === 'PER_QUINTAL' ? `${new Intl.NumberFormat('en-IN', { maximumFractionDigits: 4 }).format(value / 100)} q`
      : `${new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 }).format(value)} kg`;
const businessDateTime = (value: string) => new Date(value).toLocaleString('en-IN', { timeZone: 'Asia/Kolkata' });
const businessDate = (value: string) => new Date(value).toLocaleDateString('en-IN', { timeZone: 'Asia/Kolkata' });
const statusColor = (status: string): 'default' | 'success' | 'error' | 'warning' | 'info' =>
  status === 'COMPLETED' ? 'success' : status === 'REJECTED' || status === 'CANCELLED' ? 'error'
    : status === 'DRAFT' ? 'default' : 'info';
const apiMessage = (error: unknown, fallback: string) => {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as { message?: string } | undefined;
    return data?.message ?? fallback;
  }
  return fallback;
};
const toDraft = (form: DraftForm): PurchaseDraft => ({
  purchaseDate: form.purchaseDate,
  supplierId: Number(form.supplierId),
  brokerId: form.brokerId ? Number(form.brokerId) : null,
  vehicleNumber: form.vehicleNumber.trim(),
  driverName: form.driverName.trim(),
  driverMobile: form.driverMobile.trim(),
  remarks: form.remarks.trim(),
  chargeCodes: form.chargeCodes,
  items: form.items.map((item) => ({
    varietyId: Number(item.varietyId),
    expectedQuantityKg: Number(item.expectedQuantityKg),
    rate: Number(item.rate),
    rateUnit: item.rateUnit,
    bagWeightKg: item.bagWeightKg ? Number(item.bagWeightKg) : null,
    bagCount: item.bagCount ? Number(item.bagCount) : null,
    rateConfirmed: item.rateConfirmed,
  })),
  chargeValues: form.chargeCodes.map((code) => ({
    code,
    rate: Number(form.chargeValues[code]?.rate ?? 0),
    confirmed: form.chargeValues[code]?.confirmed ?? false,
    confirmationReason: form.chargeValues[code]?.reason.trim() || null,
  })),
});

export default function PurchasesPage() {
  const queryClient = useQueryClient();
  const canCreate = usePermission('PURCHASE_CREATE');
  const canEdit = usePermission('PURCHASE_EDIT');
  const canCancel = usePermission('PURCHASE_CANCEL');
  const canWeigh = usePermission('WEIGHMENT_RECORD');
  const canViewWeighbridge = usePermission('WEIGHMENT_VIEW');
  const canModifyWeighment = usePermission('WEIGHMENT_MODIFY');
  const canInspect = usePermission('QUALITY_INSPECT');
  const canViewQuality = usePermission('QUALITY_VIEW');
  const canManageRules = usePermission('QUALITY_RULE_MANAGE');
  const canViewBrokerCommissions = usePermission('BROKER_COMMISSION_VIEW');
  const [tab, setTab] = useState<PurchaseTab>('purchases');
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [supplierFilter, setSupplierFilter] = useState('');
  const [qualityLotFilter, setQualityLotFilter] = useState('');
  const [commissionBrokerFilter, setCommissionBrokerFilter] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [draftOpen, setDraftOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [draft, setDraft] = useState<DraftForm>(emptyDraft);
  const [draftError, setDraftError] = useState('');
  const [pageError, setPageError] = useState('');
  const [action, setAction] = useState<WorkflowAction | null>(null);
  const [actionForm, setActionForm] = useState<ActionForm>(emptyAction);
  const [actionError, setActionError] = useState('');
  const [editingWeighment, setEditingWeighment] = useState<Weighment | null>(null);
  const [weighmentEditForm, setWeighmentEditForm] = useState({ weightKg: '', reason: '' });
  const [weighmentEditError, setWeighmentEditError] = useState('');
  const [printJob, setPrintJob] = useState<PrintJob | null>(null);
  const [printing, setPrinting] = useState(false);
  const [ruleOpen, setRuleOpen] = useState(false);
  const [ruleForm, setRuleForm] = useState<RuleForm>(emptyRule);
  const [ruleError, setRuleError] = useState('');

  const lookups = useQuery({ queryKey: ['purchase-lookups'], queryFn: fetchPurchaseLookups });
  const purchaseFilters = { search, status: statusFilter, supplierId: supplierFilter, fromDate, toDate };
  const purchases = useQuery({
    queryKey: ['purchases', purchaseFilters],
    queryFn: () => fetchPurchases(purchaseFilters),
  });
  const detail = useQuery({
    queryKey: ['purchase', selectedId],
    queryFn: () => fetchPurchase(selectedId as number),
    enabled: selectedId !== null,
  });
  const stock = useQuery({ queryKey: ['paddy-stock'], queryFn: fetchPaddyStock, enabled: tab === 'stock' });
  const stockTransactions = useQuery({
    queryKey: ['paddy-stock-transactions'], queryFn: fetchPaddyStockTransactions, enabled: tab === 'stock',
  });
  const weighbridge = useQuery({
    queryKey: ['weighbridge', purchaseFilters],
    queryFn: () => fetchWeighbridge(purchaseFilters),
    enabled: tab === 'weighbridge' && canViewWeighbridge,
  });
  const commissions = useQuery({
    queryKey: ['broker-commissions', commissionBrokerFilter, fromDate, toDate],
    queryFn: () => fetchBrokerCommissions({ brokerId: commissionBrokerFilter, fromDate, toDate }),
    enabled: tab === 'commissions' && canViewBrokerCommissions,
  });
  const qualityRules = useQuery({
    queryKey: ['quality-rules'],
    queryFn: fetchQualityRules,
    enabled: tab === 'quality' && canManageRules,
  });
  const qualityReport = useQuery({
    queryKey: ['quality-report', supplierFilter, qualityLotFilter, fromDate, toDate],
    queryFn: () => fetchQualityReport({ supplierId: supplierFilter, lotNumber: qualityLotFilter, fromDate, toDate }),
    enabled: tab === 'quality' && canViewQuality,
  });

  useEffect(() => {
    if (!printing) return undefined;
    const finishPrint = () => {
      document.body.classList.remove('printing-purchase-slip');
      setPrinting(false);
    };
    document.body.classList.add('printing-purchase-slip');
    window.addEventListener('afterprint', finishPrint);
    const timer = window.setTimeout(() => window.print(), 0);
    return () => {
      window.clearTimeout(timer);
      window.removeEventListener('afterprint', finishPrint);
      document.body.classList.remove('printing-purchase-slip');
    };
  }, [printing]);

  const refreshPurchaseData = async (purchase?: PurchaseDetail) => {
    if (purchase) {
      setSelectedId(purchase.id);
      setDetailOpen(true);
    }
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['purchases'] }),
      queryClient.invalidateQueries({ queryKey: ['purchase', purchase?.id ?? selectedId] }),
      queryClient.invalidateQueries({ queryKey: ['paddy-stock'] }),
    ]);
  };
  const saveDraftMutation = useMutation({
    mutationFn: (payload: { id: number | null; draft: PurchaseDraft }) => payload.id === null
      ? createPurchase(payload.draft) : updatePurchase(payload.id, payload.draft),
    onSuccess: async (created) => {
      setDraftOpen(false);
      setEditingId(null);
      setDraftError('');
      await refreshPurchaseData(created);
    },
    onError: (error) => setDraftError(apiMessage(error, 'Could not create the purchase.')),
  });
  const actionMutation = useMutation({
    mutationFn: ({ id, name, body }: { id: number; name: string; body: unknown }) => transitionPurchase(id, name, body),
    onSuccess: async (updated) => {
      setAction(null);
      setActionError('');
      setPageError('');
      setActionForm(emptyAction());
      await refreshPurchaseData(updated);
    },
    onError: (error) => {
      const message = apiMessage(error, 'The purchase action could not be completed.');
      setActionError(message);
      setPageError(message);
    },
  });
  const modifyWeighmentMutation = useMutation({
    mutationFn: (payload: { purchaseId: number; weighmentId: number; weightKg: number; reason: string }) =>
      modifyWeighment(payload.purchaseId, payload.weighmentId, {
        weightKg: payload.weightKg, reason: payload.reason,
      }),
    onSuccess: async (updated) => {
      setEditingWeighment(null);
      setWeighmentEditForm({ weightKg: '', reason: '' });
      setWeighmentEditError('');
      await refreshPurchaseData(updated);
    },
    onError: (error) => setWeighmentEditError(apiMessage(error, 'The weighment could not be modified.')),
  });
  const qualityRuleMutation = useMutation({
    mutationFn: () => createQualityRule({
      code: ruleForm.code.trim(), name: ruleForm.name.trim(), metric: ruleForm.metric,
      minimumValue: Number(ruleForm.minimumValue), maximumValue: Number(ruleForm.maximumValue),
      effectType: ruleForm.effectType, effectValue: Number(ruleForm.effectValue),
    }),
    onSuccess: async () => {
      setRuleOpen(false);
      setRuleForm(emptyRule());
      setRuleError('');
      await queryClient.invalidateQueries({ queryKey: ['quality-rules'] });
    },
    onError: (error) => setRuleError(apiMessage(error, 'The quality rule could not be saved.')),
  });
  const deactivateRuleMutation = useMutation({
    mutationFn: deactivateQualityRule,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['quality-rules'] }),
    onError: (error) => setRuleError(apiMessage(error, 'The quality rule could not be deactivated.')),
  });

  const selected = detail.data;
  const updateLine = (index: number, field: keyof PurchaseLineForm, value: string) => {
    setDraft((current) => ({
      ...current,
      items: current.items.map((line, lineIndex) => lineIndex === index
        ? { ...line, [field]: field === 'rateConfirmed' ? value === 'true' : value } : line),
    }));
  };
  const openAction = (nextAction: WorkflowAction) => {
    if (nextAction === 'arrive' && selected) {
      actionMutation.mutate({ id: selected.id, name: 'arrive', body: {} });
      return;
    }
    if (nextAction === 'accept' && selected) {
      actionMutation.mutate({ id: selected.id, name: 'accept', body: {} });
      return;
    }
    const initial = emptyAction();
    if (nextAction === 'weighments' && selected?.status === 'UNLOADED' && selected.weighments.length > 0) {
      initial.weightType = selected.weighments[0].weightType === 'LOADED' ? 'EMPTY' : 'LOADED';
    }
    if (nextAction === 'complete' && selected) {
      initial.lineWeightsKg = Object.fromEntries(selected.items.map((item) => [item.lineNumber, '']));
    }
    setActionForm(initial);
    setActionError('');
    setAction(nextAction);
  };
  const sendAction = () => {
    if (!selected || !action) return;
    let body: Record<string, unknown> = {};
    if (action === 'weighments') {
      body = { weightKg: Number(actionForm.weightKg), weightType: actionForm.weightType, remarks: actionForm.remarks };
    } else if (action === 'quality-inspections') {
      body = {
        moisturePercent: Number(actionForm.moisturePercent),
        foreignMaterialPercent: Number(actionForm.foreignMaterialPercent),
        damagedGrainPercent: Number(actionForm.damagedGrainPercent),
        gradeId: actionForm.gradeId ? Number(actionForm.gradeId) : null,
        remarks: actionForm.remarks,
        overrideRateDeductionPerKg: actionForm.overrideRateDeductionPerKg
          ? Number(actionForm.overrideRateDeductionPerKg) : null,
        overrideWeightDeductionPercent: actionForm.overrideWeightDeductionPercent
          ? Number(actionForm.overrideWeightDeductionPercent) : null,
        overrideReason: actionForm.overrideReason.trim() || null,
      };
    } else if (action === 'reject') {
      body = { reason: actionForm.reason };
    } else if (action === 'unload') {
      body = { warehouseId: Number(actionForm.warehouseId) };
    } else if (action === 'complete') {
      body = { lineWeightsKg: Object.fromEntries(Object.entries(actionForm.lineWeightsKg).map(([key, value]) => [key, Number(value)])) };
    } else {
      body = { reason: actionForm.reason };
    }
    actionMutation.mutate({ id: selected.id, name: action, body });
  };
  const openWeighmentEdit = (weighment: Weighment) => {
    setEditingWeighment(weighment);
    setWeighmentEditForm({ weightKg: String(weighment.weightKg), reason: '' });
    setWeighmentEditError('');
  };
  const saveWeighmentEdit = () => {
    const weightKg = Number(weighmentEditForm.weightKg);
    const reason = weighmentEditForm.reason.trim();
    if (!selected || !editingWeighment || !Number.isFinite(weightKg) || weightKg <= 0 || !reason || reason.length > 500) {
      setWeighmentEditError('Enter a positive weight and an audit reason of at most 500 characters.');
      return;
    }
    modifyWeighmentMutation.mutate({
      purchaseId: selected.id,
      weighmentId: editingWeighment.id,
      weightKg,
      reason,
    });
  };

  const canStartAction = useMemo(() => {
    if (!selected) return false;
    return (selected.status === 'DRAFT' && canCreate)
      || (['VEHICLE_ARRIVED', 'UNLOADED'].includes(selected.status) && canWeigh)
      || (['FIRST_WEIGHMENT_DONE', 'QUALITY_INSPECTED'].includes(selected.status) && canInspect)
      || (selected.status === 'ACCEPTED' && canCreate)
      || (selected.status === 'SECOND_WEIGHMENT_DONE' && canCreate);
  }, [selected, canCreate, canInspect, canWeigh]);

  const openCreate = () => {
    setEditingId(null);
    setDraft(emptyDraft());
    setDraftError('');
    setDraftOpen(true);
  };
  const openEdit = (purchase: PurchaseDetail) => {
    setEditingId(purchase.id);
    setDraft({
      purchaseDate: purchase.purchaseDate,
      supplierId: String(purchase.supplierId),
      brokerId: purchase.brokerId == null ? '' : String(purchase.brokerId),
      vehicleNumber: purchase.vehicleNumber,
      driverName: purchase.driverName ?? '',
      driverMobile: purchase.driverMobile ?? '',
      remarks: purchase.remarks ?? '',
      chargeCodes: purchase.charges.map((charge) => charge.code),
      chargeValues: Object.fromEntries(purchase.charges.map((charge) => [charge.code, {
        rate: String(charge.rate), confirmed: true, reason: '',
      }])),
      items: purchase.items.map((item) => ({
        varietyId: String(item.varietyId), expectedQuantityKg: String(item.expectedQuantityKg),
        rate: String(item.rate), rateUnit: item.rateUnit, bagWeightKg: item.bagWeightKg == null ? '' : String(item.bagWeightKg),
        bagCount: item.bagCount == null ? '' : String(item.bagCount),
        rateConfirmed: true,
      })),
    });
    setDraftError('');
    setDraftOpen(true);
  };
  const submitDraft = () => {
    if (!draft.purchaseDate || !draft.supplierId || !draft.vehicleNumber.trim()
      || draft.items.some((item) => !item.varietyId || !item.expectedQuantityKg || !item.rate
        || !item.rateConfirmed || (item.rateUnit === 'PER_BAG' && !item.bagWeightKg))
      || draft.chargeCodes.some((code) => !draft.chargeValues[code]?.confirmed
        || draft.chargeValues[code]?.rate === '')) {
      setDraftError('Complete the date, supplier, vehicle, and every purchase line before saving.');
      return;
    }
    saveDraftMutation.mutate({ id: editingId, draft: toDraft(draft) });
  };

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box display="flex" alignItems={{ xs: 'stretch', sm: 'center' }} justifyContent="space-between" gap={2}
        flexDirection={{ xs: 'column', sm: 'row' }}>
        <Box>
          <Typography variant="h1">Purchase &amp; weighbridge</Typography>
          <Typography color="text.secondary" sx={{ mt: 0.75 }}>
            Track paddy purchases through vehicle arrival, weighment, quality acceptance, unloading, and stock receipt.
          </Typography>
        </Box>
        {canCreate && <Button variant="contained" startIcon={<AddRounded />} onClick={openCreate}>New purchase</Button>}
      </Box>

      <Stack direction="row" spacing={1} flexWrap="wrap">
        {([
          ['purchases', 'Purchases'],
          ...(canViewWeighbridge ? [['weighbridge', 'Weighbridge register']] : []),
          ['stock', 'Paddy stock'],
          ...(canViewQuality ? [['quality', 'Quality inspections']] : []),
          ...(canViewBrokerCommissions ? [['commissions', 'Broker commissions']] : []),
        ] as Array<[typeof tab, string]>).map(([value, label]) => (
          <Button key={value} variant={tab === value ? 'contained' : 'outlined'} onClick={() => setTab(value)}>{label}</Button>
        ))}
      </Stack>

      {tab === 'purchases' && (
        <Stack spacing={2}>
          {pageError && <Alert severity="error" onClose={() => setPageError('')}>{pageError}</Alert>}
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5}>
            <TextField label="Search purchase, vehicle, supplier" value={search} onChange={(event) => setSearch(event.target.value)} />
            <FormControl fullWidth size="small"><InputLabel>Status</InputLabel><Select label="Status" value={statusFilter}
              onChange={(event) => setStatusFilter(event.target.value)}>
              <MenuItem value="">All statuses</MenuItem>
              {['DRAFT', 'VEHICLE_ARRIVED', 'FIRST_WEIGHMENT_DONE', 'QUALITY_INSPECTED', 'ACCEPTED', 'REJECTED',
                'UNLOADED', 'SECOND_WEIGHMENT_DONE', 'COMPLETED', 'CANCELLED'].map((status) =>
                  <MenuItem key={status} value={status}>{status.replaceAll('_', ' ')}</MenuItem>)}
            </Select></FormControl>
            <LookupSelect label="Supplier" value={supplierFilter} rows={lookups.data?.suppliers ?? []} optional
              onChange={setSupplierFilter} />
          </Stack>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
            <TextField label="From date" type="date" InputLabelProps={{ shrink: true }} value={fromDate}
              onChange={(event) => setFromDate(event.target.value)} />
            <TextField label="To date" type="date" InputLabelProps={{ shrink: true }} value={toDate}
              onChange={(event) => setToDate(event.target.value)} />
          </Stack>
          {purchases.isLoading ? <CircularProgress /> : purchases.isError
            ? <Alert severity="error">Purchases could not be loaded. {apiMessage(purchases.error, '')}</Alert>
            : <Card><CardContent sx={{ p: 0 }}>
              <Table size="small">
                <TableHead><TableRow>
                  <TableCell>Purchase</TableCell><TableCell>Date</TableCell><TableCell>Supplier</TableCell>
                  <TableCell>Vehicle</TableCell><TableCell align="right">Expected</TableCell>
                  <TableCell>Status</TableCell><TableCell align="right">Payable</TableCell><TableCell align="right">Details</TableCell>
                </TableRow></TableHead>
                <TableBody>
                  {purchases.data?.items.map((purchase) => (
                    <TableRow hover key={purchase.id} selected={selectedId === purchase.id}
                      onClick={() => { setSelectedId(purchase.id); setDetailOpen(true); }} sx={{ cursor: 'pointer' }}>
                      <TableCell>{purchase.purchaseNumber}</TableCell>
                      <TableCell>{purchase.purchaseDate}</TableCell>
                      <TableCell>{purchase.supplierName}</TableCell>
                      <TableCell>{purchase.vehicleNumber}</TableCell>
                      <TableCell align="right">{quantity(purchase.expectedQuantityKg)}</TableCell>
                      <TableCell><Chip size="small" color={statusColor(purchase.status)} label={purchase.status.replaceAll('_', ' ')} /></TableCell>
                      <TableCell align="right">{money(purchase.payableAmount)}</TableCell>
                      <TableCell align="right">
                        <Button size="small" onClick={(event) => {
                          event.stopPropagation();
                          setSelectedId(purchase.id);
                          setDetailOpen(true);
                        }}>View details</Button>
                      </TableCell>
                    </TableRow>
                  ))}
                  {!purchases.data?.items.length && <TableRow><TableCell colSpan={8}>
                    <Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>No purchases found.</Typography>
                  </TableCell></TableRow>}
                </TableBody>
              </Table>
            </CardContent></Card>}
        </Stack>
      )}

      {tab === 'weighbridge' && canViewWeighbridge && (
        <Stack spacing={2}>
          <Typography variant="h2">Vehicle weighbridge register</Typography>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5}>
            <TextField label="Search purchase, vehicle, supplier" value={search} onChange={(event) => setSearch(event.target.value)} />
            <FormControl fullWidth size="small"><InputLabel>Status</InputLabel><Select label="Status" value={statusFilter}
              onChange={(event) => setStatusFilter(event.target.value)}>
              <MenuItem value="">All statuses</MenuItem>
              {['DRAFT', 'VEHICLE_ARRIVED', 'FIRST_WEIGHMENT_DONE', 'QUALITY_INSPECTED', 'ACCEPTED', 'REJECTED',
                'UNLOADED', 'SECOND_WEIGHMENT_DONE', 'COMPLETED', 'CANCELLED'].map((status) =>
                <MenuItem key={status} value={status}>{status.replaceAll('_', ' ')}</MenuItem>)}
            </Select></FormControl>
            <LookupSelect label="Supplier" value={supplierFilter} rows={lookups.data?.suppliers ?? []} optional
              onChange={setSupplierFilter} />
          </Stack>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
            <TextField label="From date" type="date" InputLabelProps={{ shrink: true }} value={fromDate}
              onChange={(event) => setFromDate(event.target.value)} />
            <TextField label="To date" type="date" InputLabelProps={{ shrink: true }} value={toDate}
              onChange={(event) => setToDate(event.target.value)} />
          </Stack>
          {weighbridge.isLoading ? <CircularProgress /> : weighbridge.isError
            ? <Alert severity="error">Weighbridge entries could not be loaded. {apiMessage(weighbridge.error, '')}</Alert>
            : <Card><CardContent sx={{ p: 0 }}>
              <Table size="small">
                <TableHead><TableRow>
                  <TableCell>Purchase / date</TableCell><TableCell>Vehicle / supplier</TableCell>
                  <TableCell>First reading</TableCell><TableCell>Second reading</TableCell>
                  <TableCell>Gross</TableCell><TableCell>Tare</TableCell><TableCell>Net</TableCell><TableCell>Status</TableCell>
                </TableRow></TableHead>
                <TableBody>{weighbridge.data?.map((row) => <WeighbridgeTableRow key={row.purchaseId} row={row}
                  onOpen={() => { setSelectedId(row.purchaseId); setDetailOpen(true); }} />)}
                  {!weighbridge.data?.length && <TableRow><TableCell colSpan={8}>No weighbridge entries match these filters.</TableCell></TableRow>}
                </TableBody>
              </Table>
            </CardContent></Card>}
          <Typography variant="caption" color="text.secondary">
            Weights are shown in kilograms, quintals, and metric tons. Open a purchase row to record the next reading or print its slips.
          </Typography>
        </Stack>
      )}

      {tab === 'stock' && (
        stock.isLoading || stockTransactions.isLoading ? <CircularProgress /> : stock.isError || stockTransactions.isError
          ? <Alert severity="error">Paddy stock could not be loaded.</Alert>
          : <Stack spacing={2}>
            <Card><CardContent sx={{ p: 0 }}>
              <Table size="small">
                <TableHead><TableRow><TableCell>Lot</TableCell><TableCell>Variety</TableCell><TableCell>Warehouse</TableCell>
                  <TableCell align="right">Available balance</TableCell></TableRow></TableHead>
                <TableBody>
                  {stock.data?.map((row) => <TableRow key={`${row.lotId}-${row.warehouseId}`}>
                    <TableCell>{row.lotNumber}</TableCell><TableCell>{row.varietyName} ({row.varietyCode})</TableCell>
                    <TableCell>{row.warehouseName}</TableCell><TableCell align="right">{quantity(row.quantityKg)}</TableCell>
                  </TableRow>)}
                  {!stock.data?.length && <TableRow><TableCell colSpan={4}>No paddy has been received into stock yet.</TableCell></TableRow>}
                </TableBody>
              </Table>
            </CardContent></Card>
            <Typography variant="h2">Paddy stock ledger</Typography>
            <Card><CardContent sx={{ p: 0 }}>
              <Table size="small"><TableHead><TableRow><TableCell>Occurred</TableCell><TableCell>Movement</TableCell>
                <TableCell>Lot / Variety</TableCell><TableCell>Warehouse</TableCell><TableCell>Reference</TableCell>
                <TableCell align="right">Quantity change</TableCell></TableRow></TableHead>
                <TableBody>{stockTransactions.data?.map((entry) => <TableRow key={entry.id}>
                  <TableCell>{businessDateTime(entry.occurredAt)}</TableCell>
                  <TableCell>{entry.transactionType.replaceAll('_', ' ')}</TableCell>
                  <TableCell>{entry.lotNumber} · {entry.varietyName}</TableCell>
                  <TableCell>{entry.warehouseName} ({entry.warehouseCode})</TableCell>
                  <TableCell>{entry.sourceType} #{entry.sourceId}</TableCell>
                  <TableCell align="right">{quantity(entry.quantityDeltaKg)}</TableCell>
                </TableRow>)}
                  {!stockTransactions.data?.length && <TableRow><TableCell colSpan={6}>No stock ledger entries.</TableCell></TableRow>}
                </TableBody>
              </Table>
            </CardContent></Card>
          </Stack>
      )}

      {tab === 'quality' && canViewQuality && (
        <Stack spacing={2}>
          {ruleError && <Alert severity="error" onClose={() => setRuleError('')}>{ruleError}</Alert>}
          <Typography variant="h2">Quality inspections</Typography>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
            <LookupSelect label="Supplier filter" value={supplierFilter} rows={lookups.data?.suppliers ?? []} optional
              onChange={setSupplierFilter} />
            <TextField label="Paddy lot number" value={qualityLotFilter}
              onChange={(event) => setQualityLotFilter(event.target.value)} />
            <TextField label="From date" type="date" InputLabelProps={{ shrink: true }} value={fromDate}
              onChange={(event) => setFromDate(event.target.value)} />
            <TextField label="To date" type="date" InputLabelProps={{ shrink: true }} value={toDate}
              onChange={(event) => setToDate(event.target.value)} />
          </Stack>
          {qualityReport.isLoading ? <CircularProgress /> : qualityReport.isError
            ? <Alert severity="error">Quality inspection report could not be loaded.</Alert>
            : <Card><CardContent sx={{ p: 0 }}>
              <Table size="small"><TableHead><TableRow>
                <TableCell>Inspected</TableCell><TableCell>Inspector</TableCell><TableCell>Purchase</TableCell><TableCell>Supplier</TableCell>
                <TableCell>Vehicle / lots</TableCell><TableCell>Decision</TableCell><TableCell>Moisture</TableCell>
                <TableCell>Foreign</TableCell><TableCell>Damaged</TableCell><TableCell>Configured effect</TableCell>
              </TableRow></TableHead><TableBody>
                  {qualityReport.data?.map((entry) => <TableRow key={entry.id}>
                    <TableCell>{businessDate(entry.inspectedAt)}</TableCell>
                    <TableCell>{entry.inspectorName}</TableCell>
                    <TableCell>{entry.purchaseNumber}</TableCell><TableCell>{entry.supplierName}</TableCell>
                    <TableCell>{entry.vehicleNumber}{entry.lotNumbers ? ` · ${entry.lotNumbers}` : ''}</TableCell>
                    <TableCell><Chip size="small" color={entry.decision === 'ACCEPT' ? 'success'
                      : entry.decision === 'REJECT' ? 'error' : 'warning'} label={entry.decision} /></TableCell>
                    <TableCell>{entry.moisturePercent}%</TableCell><TableCell>{entry.foreignMaterialPercent}%</TableCell>
                    <TableCell>{entry.damagedGrainPercent}%</TableCell>
                    <TableCell>{entry.matchedRules === '[]' ? 'No matching rule' : entry.matchedRules}</TableCell>
                  </TableRow>)}
                  {!qualityReport.data?.length && <TableRow><TableCell colSpan={10}>No quality inspections match these filters.</TableCell></TableRow>}
                </TableBody></Table>
            </CardContent></Card>}
          {canManageRules && <>
            <Box display="flex" justifyContent="space-between" alignItems="center">
              <Box><Typography variant="h2">Configured quality deductions</Typography>
                <Typography color="text.secondary">No quality deduction is applied unless a configured rule matches.</Typography></Box>
              <Button variant="contained" startIcon={<AddRounded />} onClick={() => { setRuleForm(emptyRule()); setRuleError(''); setRuleOpen(true); }}>
                Add rule
              </Button>
            </Box>
            {qualityRules.isLoading ? <CircularProgress /> : qualityRules.isError
              ? <Alert severity="error">Quality deduction rules could not be loaded.</Alert>
              : <Card><CardContent sx={{ p: 0 }}>
                <Table size="small"><TableHead><TableRow>
                  <TableCell>Rule</TableCell><TableCell>Metric range (%)</TableCell><TableCell>Effect</TableCell><TableCell />
                </TableRow></TableHead><TableBody>
                    {qualityRules.data?.map((rule) => <TableRow key={rule.id}>
                      <TableCell>{rule.name} ({rule.code})</TableCell>
                      <TableCell>{rule.metric.replaceAll('_', ' ')}: {rule.minimumValue} – {rule.maximumValue}</TableCell>
                      <TableCell>{rule.effectType === 'RATE_PER_KG' ? `${money(rule.effectValue)} / kg` : `${rule.effectValue}% weight deduction`}</TableCell>
                      <TableCell align="right"><Button color="error" disabled={!rule.active || deactivateRuleMutation.isPending}
                        onClick={() => deactivateRuleMutation.mutate(rule.id)}>Deactivate</Button></TableCell>
                    </TableRow>)}
                    {!qualityRules.data?.length && <TableRow><TableCell colSpan={4}>No rules configured. Quality inspections will apply no deductions.</TableCell></TableRow>}
                  </TableBody></Table>
              </CardContent></Card>}
          </>}
        </Stack>
      )}

      {tab === 'commissions' && canViewBrokerCommissions && (
        <Stack spacing={2}>
          <Typography variant="h2">Broker commission payables</Typography>
          <Alert severity="info">
            Paddy purchase amounts are payable to the selected supplier. Broker commissions are calculated from each broker’s agreed rate (or configured default) and tracked separately.
          </Alert>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
            <LookupSelect label="Broker" value={commissionBrokerFilter} rows={lookups.data?.brokers ?? []} optional
              onChange={setCommissionBrokerFilter} />
            <TextField label="From date" type="date" InputLabelProps={{ shrink: true }} value={fromDate}
              onChange={(event) => setFromDate(event.target.value)} />
            <TextField label="To date" type="date" InputLabelProps={{ shrink: true }} value={toDate}
              onChange={(event) => setToDate(event.target.value)} />
          </Stack>
          {commissions.isLoading ? <CircularProgress /> : commissions.isError
            ? <Alert severity="error">Broker commission report could not be loaded. {apiMessage(commissions.error, '')}</Alert>
            : <Card><CardContent sx={{ p: 0 }}>
              <Table size="small">
                <TableHead><TableRow>
                  <TableCell>Purchase / date</TableCell><TableCell>Broker</TableCell><TableCell>Supplier</TableCell>
                  <TableCell>Vehicle</TableCell><TableCell>Commission rule</TableCell>
                  <TableCell align="right">Commission base</TableCell><TableCell align="right">Payable to broker</TableCell><TableCell>Status</TableCell>
                </TableRow></TableHead>
                <TableBody>{commissions.data?.map((row) => <BrokerCommissionTableRow key={row.id} row={row} />)}
                  {!commissions.data?.length && <TableRow><TableCell colSpan={8}>No broker commissions match these filters.</TableCell></TableRow>}
                </TableBody>
              </Table>
            </CardContent></Card>}
          {commissions.data && commissions.data.length > 0 && <Typography align="right" fontWeight={700}>
            Total broker commissions: {money(commissions.data.reduce((total, row) => total + row.commissionAmount, 0))}
          </Typography>}
        </Stack>
      )}

      <Dialog
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        fullWidth
        maxWidth="xl"
        scroll="paper"
      >
        <DialogTitle>Purchase details</DialogTitle>
        <DialogContent dividers>
          <PurchaseDetails
            purchase={selected}
            loading={detail.isLoading}
            canStartAction={canStartAction}
            canCreate={canCreate}
            canEdit={canEdit}
            canCancel={canCancel}
            canModifyWeighment={canModifyWeighment}
            onAction={openAction}
            onCancel={() => openAction('cancel')}
            onEdit={() => selected && openEdit(selected)}
            onModifyWeighment={openWeighmentEdit}
            onPrintReceipt={() => selected && setPrintJob({ purchase: selected, mode: 'receipt' })}
            onPrintWeighment={(weighment) => selected && setPrintJob({
              purchase: selected, mode: 'weighment', weighment,
            })}
            onRefresh={() => void detail.refetch()}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDetailOpen(false)}>Close details</Button>
        </DialogActions>
      </Dialog>

      <Dialog
        open={printJob !== null}
        onClose={() => setPrintJob(null)}
        fullWidth
        maxWidth="sm"
        aria-labelledby="purchase-print-preview-title"
      >
        <DialogTitle id="purchase-print-preview-title">
          {printJob?.mode === 'weighment' ? 'Weighment slip preview' : 'Purchase receipt preview'}
        </DialogTitle>
        <DialogContent dividers>
          {printJob && <PurchasePrintView
            purchase={printJob.purchase}
            mode={printJob.mode}
            weighment={printJob.weighment}
          />}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setPrintJob(null)}>Close preview</Button>
          <Button variant="contained" startIcon={<PrintRounded />} onClick={() => setPrinting(true)}>
            Print {printJob?.mode === 'weighment' ? 'slip' : 'receipt'}
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog open={draftOpen} onClose={() => setDraftOpen(false)} fullWidth maxWidth="md">
        <DialogTitle>{editingId === null ? 'New paddy purchase' : 'Edit draft purchase'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {draftError && <Alert severity="error">{draftError}</Alert>}
            {!lookups.data && <Alert severity="info">Loading supplier, paddy variety, charge, and warehouse setup…</Alert>}
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <TextField label="Purchase date" type="date" InputLabelProps={{ shrink: true }} value={draft.purchaseDate}
                onChange={(event) => setDraft((current) => ({ ...current, purchaseDate: event.target.value }))} />
              <LookupSelect label="Supplier" value={draft.supplierId} rows={lookups.data?.suppliers ?? []}
                onChange={(value) => setDraft((current) => ({ ...current, supplierId: value }))} />
              <LookupSelect label="Broker (optional)" value={draft.brokerId} rows={lookups.data?.brokers ?? []} optional
                onChange={(value) => setDraft((current) => ({ ...current, brokerId: value }))} />
            </Stack>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <TextField label="Vehicle registration" value={draft.vehicleNumber}
                onChange={(event) => setDraft((current) => ({ ...current, vehicleNumber: event.target.value.toUpperCase() }))} />
              <TextField label="Driver name" value={draft.driverName}
                onChange={(event) => setDraft((current) => ({ ...current, driverName: event.target.value }))} />
              <TextField label="Driver mobile" value={draft.driverMobile}
                onChange={(event) => setDraft((current) => ({ ...current, driverMobile: event.target.value }))} />
            </Stack>
            <Divider />
            <Box display="flex" justifyContent="space-between" alignItems="center">
              <Typography variant="h3">Paddy lines</Typography>
              <Button onClick={() => setDraft((current) => ({ ...current, items: [...current.items, emptyLine()] }))}>Add line</Button>
            </Box>
            {draft.items.map((line, index) => (
              <Card variant="outlined" key={index}><CardContent>
                <Stack spacing={1.5}>
                  <Box display="flex" justifyContent="space-between" alignItems="center">
                    <Typography fontWeight={700}>Line {index + 1}</Typography>
                    {draft.items.length > 1 && <Button color="error" onClick={() => setDraft((current) => ({
                      ...current, items: current.items.filter((_, lineIndex) => lineIndex !== index),
                    }))}>Remove</Button>}
                  </Box>
                  <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
                    <LookupSelect label="Paddy variety" value={line.varietyId} rows={lookups.data?.varieties ?? []}
                      onChange={(value) => updateLine(index, 'varietyId', value)} />
                    <TextField label="Expected quantity (kg)" type="number" value={line.expectedQuantityKg}
                      onChange={(event) => updateLine(index, 'expectedQuantityKg', event.target.value)} />
                    <TextField label="Rate" type="number" value={line.rate}
                      onChange={(event) => updateLine(index, 'rate', event.target.value)} />
                    <FormControlLabel control={<Checkbox checked={line.rateConfirmed}
                      onChange={(event) => updateLine(index, 'rateConfirmed', event.target.checked ? 'true' : 'false')} />}
                      label="Confirm this purchase rate" />
                    <FormControl fullWidth size="small"><InputLabel>Rate unit</InputLabel>
                      <Select label="Rate unit" value={line.rateUnit} onChange={(event) => updateLine(index, 'rateUnit', event.target.value)}>
                        <MenuItem value="PER_QUINTAL">Per quintal</MenuItem><MenuItem value="PER_KG">Per kg</MenuItem>
                        <MenuItem value="PER_BAG">Per bag</MenuItem>
                      </Select>
                    </FormControl>
                  </Stack>
                  <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
                    {line.rateUnit === 'PER_BAG' && <TextField label="Configured bag weight (kg)" type="number" value={line.bagWeightKg}
                      onChange={(event) => updateLine(index, 'bagWeightKg', event.target.value)} />}
                    <TextField label="Bag count (required if a per-bag deduction is configured)" type="number" value={line.bagCount}
                      onChange={(event) => updateLine(index, 'bagCount', event.target.value)} />
                  </Stack>
                </Stack>
              </CardContent></Card>
            ))}
            <Typography variant="h3">Configured purchase charges</Typography>
            <Stack direction="row" flexWrap="wrap">
              {(lookups.data?.charges ?? []).map((charge) => <FormControlLabel key={charge.id}
                control={<Checkbox checked={draft.chargeCodes.includes(charge.code)} onChange={(event) => setDraft((current) => ({
                  ...current, chargeCodes: event.target.checked
                    ? [...current.chargeCodes, charge.code] : current.chargeCodes.filter((code) => code !== charge.code),
                  chargeValues: event.target.checked
                    ? { ...current.chargeValues, [charge.code]: current.chargeValues[charge.code] ?? { rate: '', confirmed: false, reason: '' } }
                    : current.chargeValues,
                }))} />}
                label={charge.name} />)}
            </Stack>
            {draft.chargeCodes.map((code) => {
              const charge = (lookups.data?.charges ?? []).find((item) => item.code === code);
              const value = draft.chargeValues[code] ?? { rate: '', confirmed: false, reason: '' };
              return <Card variant="outlined" key={code}><CardContent>
                <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
                  <Typography sx={{ minWidth: 180, alignSelf: 'center' }} fontWeight={700}>{charge?.name ?? code}</Typography>
                  <TextField label="Charge value" type="number" value={value.rate}
                    onChange={(event) => setDraft((current) => ({ ...current, chargeValues: {
                      ...current.chargeValues, [code]: { ...value, rate: event.target.value },
                    } }))} />
                  <TextField label="Confirmation reason (optional)" value={value.reason}
                    onChange={(event) => setDraft((current) => ({ ...current, chargeValues: {
                      ...current.chargeValues, [code]: { ...value, reason: event.target.value },
                    } }))} />
                  <FormControlLabel control={<Checkbox checked={value.confirmed}
                    onChange={(event) => setDraft((current) => ({ ...current, chargeValues: {
                      ...current.chargeValues, [code]: { ...value, confirmed: event.target.checked },
                    } }))} />} label="Confirm value" />
                </Stack>
              </CardContent></Card>;
            })}
            <TextField label="Remarks" multiline minRows={2} value={draft.remarks}
              onChange={(event) => setDraft((current) => ({ ...current, remarks: event.target.value }))} />
          </Stack>
        </DialogContent>
        <DialogActions><Button onClick={() => setDraftOpen(false)}>Close</Button>
          <Button variant="contained" disabled={saveDraftMutation.isPending || lookups.isLoading} onClick={submitDraft}>
            {saveDraftMutation.isPending ? 'Saving…' : 'Save draft'}
          </Button></DialogActions>
      </Dialog>

      <Dialog open={Boolean(action)} onClose={() => setAction(null)} fullWidth maxWidth="sm">
        <DialogTitle>{actionTitle(action)}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {actionError && <Alert severity="error">{actionError}</Alert>}
            {action === 'weighments' && <>
              <Alert severity="info">{selected?.status === 'UNLOADED'
                ? `Second reading should be ${selected.weighments[0]?.weightType === 'LOADED' ? 'EMPTY' : 'LOADED'}; net weight is calculated automatically.`
                : 'Record the first vehicle reading. Either LOADED or EMPTY may be weighed first.'}</Alert>
              <TextField label="Vehicle weight (kg)" type="number" value={actionForm.weightKg}
                onChange={(event) => setActionForm((current) => ({ ...current, weightKg: event.target.value }))} />
              <FormControl fullWidth><InputLabel>Vehicle state</InputLabel>
                <Select label="Vehicle state" value={actionForm.weightType}
                  onChange={(event) => setActionForm((current) => ({ ...current, weightType: event.target.value }))}>
                  <MenuItem value="LOADED">Loaded</MenuItem><MenuItem value="EMPTY">Empty</MenuItem>
                </Select>
              </FormControl>
              {selected?.status === 'UNLOADED' && selected.weighments[0] && Number(actionForm.weightKg) > 0
                && actionForm.weightType !== selected.weighments[0].weightType && (() => {
                  const first = selected.weighments[0];
                  const nextWeight = Number(actionForm.weightKg);
                  const gross = first.weightType === 'LOADED' ? first.weightKg : nextWeight;
                  const tare = first.weightType === 'EMPTY' ? first.weightKg : nextWeight;
                  const net = gross - tare;
                  return net >= 0
                    ? <Alert severity="success">Live net calculation: {weighmentQuantity(gross)} gross − {weighmentQuantity(tare)} tare = <strong>{weighmentQuantity(net)}</strong></Alert>
                    : <Alert severity="error">Gross ({weighmentQuantity(gross)}) cannot be less than tare ({weighmentQuantity(tare)}).</Alert>;
                })()}
              <TextField label="Remarks" value={actionForm.remarks}
                onChange={(event) => setActionForm((current) => ({ ...current, remarks: event.target.value }))} />
            </>}
            {action === 'quality-inspections' && <>
              <Alert severity="info">A matching configured quality rule applies its saved deduction. If no rule matches a metric, no deduction is applied for that metric.</Alert>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
                <TextField label="Moisture (%)" type="number" value={actionForm.moisturePercent}
                  onChange={(event) => setActionForm((current) => ({ ...current, moisturePercent: event.target.value }))} />
                <TextField label="Foreign material (%)" type="number" value={actionForm.foreignMaterialPercent}
                  onChange={(event) => setActionForm((current) => ({ ...current, foreignMaterialPercent: event.target.value }))} />
                <TextField label="Damaged grain (%)" type="number" value={actionForm.damagedGrainPercent}
                  onChange={(event) => setActionForm((current) => ({ ...current, damagedGrainPercent: event.target.value }))} />
              </Stack>
              <LookupSelect label="Quality grade (optional)" value={actionForm.gradeId} rows={lookups.data?.grades ?? []} optional
                onChange={(value) => setActionForm((current) => ({ ...current, gradeId: value }))} />
              <Alert severity="warning">Override suggested cuts only when authorized. Leave both override values blank to use the suggested rules.</Alert>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
                <TextField label="Override rate cut (₹/kg)" type="number" value={actionForm.overrideRateDeductionPerKg}
                  onChange={(event) => setActionForm((current) => ({ ...current, overrideRateDeductionPerKg: event.target.value }))} />
                <TextField label="Override weight cut (%)" type="number" value={actionForm.overrideWeightDeductionPercent}
                  onChange={(event) => setActionForm((current) => ({ ...current, overrideWeightDeductionPercent: event.target.value }))} />
              </Stack>
              <TextField label="Override reason" multiline value={actionForm.overrideReason}
                onChange={(event) => setActionForm((current) => ({ ...current, overrideReason: event.target.value }))} />
              <TextField label="Inspection remarks" multiline value={actionForm.remarks}
                onChange={(event) => setActionForm((current) => ({ ...current, remarks: event.target.value }))} />
            </>}
            {action === 'reject' && <TextField required label="Rejection reason" multiline minRows={2}
              value={actionForm.reason} onChange={(event) => setActionForm((current) => ({
                ...current, reason: event.target.value,
              }))} />}
            {action === 'unload' && <LookupSelect label="Paddy warehouse" value={actionForm.warehouseId}
              rows={lookups.data?.paddyWarehouses ?? []}
              onChange={(value) => setActionForm((current) => ({ ...current, warehouseId: value }))} />}
            {action === 'complete' && <>
              <Alert severity="info">Enter the actual received weight allocated to each variety line. The total must equal the weighbridge net weight ({quantity(selected?.netWeightKg)}). Paddy stock records the received net weight; configured payable deductions affect the payable calculation.</Alert>
              {selected?.items.map((item) => <TextField key={item.lineNumber}
                label={`Line ${item.lineNumber} · ${item.varietyName} · ${quantity(item.expectedQuantityKg)}`}
                type="number" value={actionForm.lineWeightsKg[item.lineNumber] ?? ''}
                onChange={(event) => setActionForm((current) => ({
                  ...current, lineWeightsKg: { ...current.lineWeightsKg, [item.lineNumber]: event.target.value },
                }))} />)}
                <Card variant="outlined"><CardContent>
                  <Typography variant="h3">Confirm full breakdown</Typography>
                  {selected?.items.map((item) => <Typography key={item.lineNumber} variant="body2">
                    Line {item.lineNumber}: {item.varietyName} · {item.rateUnit.replaceAll('_', ' ').toLowerCase()} · rate {item.rate}
                  </Typography>)}
                  {selected?.charges.map((charge) => <Typography key={charge.code} variant="body2">
                    {charge.name}: {charge.rateBasis.replaceAll('_', ' ')} at {charge.rate}
                  </Typography>)}
                  {selected?.qualityInspection && <Typography variant="body2">
                    Quality cut: {selected.qualityInspection.rateDeductionPerKg} ₹/kg and {selected.qualityInspection.weightDeductionPercent}% weight
                  </Typography>}
                </CardContent></Card>
            </>}
            {action === 'cancel' && <TextField required label="Cancellation reason" multiline minRows={2}
              value={actionForm.reason} onChange={(event) => setActionForm((current) => ({ ...current, reason: event.target.value }))} />}
          </Stack>
        </DialogContent>
        <DialogActions><Button onClick={() => setAction(null)}>Close</Button>
          <Button variant="contained" color={action === 'cancel' ? 'error' : 'primary'}
            disabled={actionMutation.isPending} onClick={sendAction}>
            {actionMutation.isPending ? 'Saving…' : action === 'cancel' ? 'Cancel purchase' : 'Confirm'}
          </Button></DialogActions>
      </Dialog>

      <Dialog
        open={editingWeighment !== null}
        onClose={() => setEditingWeighment(null)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Modify weighment</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {weighmentEditError && <Alert severity="error">{weighmentEditError}</Alert>}
            <Alert severity="warning">
              This change is audited and recalculates the purchase net weight. Completed purchases need a separate stock-correction workflow.
            </Alert>
            <TextField
              required
              label="Vehicle weight (kg)"
              type="number"
              inputProps={{ min: 0.0001, step: 0.0001 }}
              value={weighmentEditForm.weightKg}
              onChange={(event) => setWeighmentEditForm((current) => ({ ...current, weightKg: event.target.value }))}
            />
            <TextField
              required
              label="Audit reason"
              multiline
              minRows={2}
              inputProps={{ maxLength: 500 }}
              value={weighmentEditForm.reason}
              onChange={(event) => setWeighmentEditForm((current) => ({ ...current, reason: event.target.value }))}
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setEditingWeighment(null)} disabled={modifyWeighmentMutation.isPending}>Close</Button>
          <Button
            variant="contained"
            onClick={saveWeighmentEdit}
            disabled={modifyWeighmentMutation.isPending || !weighmentEditForm.reason.trim()}
          >
            {modifyWeighmentMutation.isPending ? 'Saving…' : 'Save audited change'}
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog open={ruleOpen} onClose={() => setRuleOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>Configure a quality deduction rule</DialogTitle>
        <DialogContent><Stack spacing={2} sx={{ pt: 1 }}>
          {ruleError && <Alert severity="error">{ruleError}</Alert>}
          <Alert severity="info">Rules use a minimum-inclusive and maximum-exclusive percentage range. Overlapping ranges for one metric are rejected.</Alert>
          <TextField label="Rule code" value={ruleForm.code} onChange={(event) => setRuleForm((current) => ({ ...current, code: event.target.value }))} />
          <TextField label="Rule name" value={ruleForm.name} onChange={(event) => setRuleForm((current) => ({ ...current, name: event.target.value }))} />
          <FormControl fullWidth><InputLabel>Metric</InputLabel><Select label="Metric" value={ruleForm.metric}
            onChange={(event) => setRuleForm((current) => ({ ...current, metric: event.target.value }))}>
            <MenuItem value="MOISTURE">Moisture</MenuItem><MenuItem value="FOREIGN_MATERIAL">Foreign material</MenuItem>
            <MenuItem value="DAMAGED_GRAIN">Damaged grain</MenuItem>
          </Select></FormControl>
          <Stack direction="row" spacing={2}>
            <TextField label="Minimum (%)" type="number" value={ruleForm.minimumValue}
              onChange={(event) => setRuleForm((current) => ({ ...current, minimumValue: event.target.value }))} />
            <TextField label="Maximum (%)" type="number" value={ruleForm.maximumValue}
              onChange={(event) => setRuleForm((current) => ({ ...current, maximumValue: event.target.value }))} />
          </Stack>
          <FormControl fullWidth><InputLabel>Effect</InputLabel><Select label="Effect" value={ruleForm.effectType}
            onChange={(event) => setRuleForm((current) => ({ ...current, effectType: event.target.value }))}>
            <MenuItem value="RATE_PER_KG">Reduce purchase rate (INR per kg)</MenuItem>
            <MenuItem value="WEIGHT_PERCENT">Deduct payable weight (%)</MenuItem>
          </Select></FormControl>
          <TextField label={ruleForm.effectType === 'RATE_PER_KG' ? 'Rate deduction (INR/kg)' : 'Weight deduction (%)'}
            type="number" value={ruleForm.effectValue}
            onChange={(event) => setRuleForm((current) => ({ ...current, effectValue: event.target.value }))} />
        </Stack></DialogContent>
        <DialogActions><Button onClick={() => setRuleOpen(false)}>Close</Button>
          <Button variant="contained" disabled={qualityRuleMutation.isPending} onClick={() => qualityRuleMutation.mutate()}>
            Save quality rule
          </Button></DialogActions>
      </Dialog>
    </Stack>
  );
}

function LookupSelect({ label, value, rows, onChange, optional = false }: {
  label: string; value: string; rows: MasterLookup[]; onChange: (value: string) => void; optional?: boolean;
}) {
  return (
    <FormControl fullWidth size="small">
      <InputLabel>{label}</InputLabel>
      <Select label={label} value={value} onChange={(event) => onChange(event.target.value)}>
        {optional && <MenuItem value=""><em>None</em></MenuItem>}
        {rows.map((row) => <MenuItem key={row.id} value={String(row.id)}>{row.name} ({row.code})</MenuItem>)}
      </Select>
    </FormControl>
  );
}

function PurchaseDetails({
  purchase, loading, canStartAction, canCreate, canEdit, canCancel, canModifyWeighment,
  onAction, onCancel, onEdit, onModifyWeighment, onPrintReceipt, onPrintWeighment, onRefresh,
}: {
  purchase: PurchaseDetail | undefined; loading: boolean; canStartAction: boolean; canCreate: boolean;
  canEdit: boolean; canCancel: boolean; canModifyWeighment: boolean; onAction: (action: WorkflowAction) => void;
  onCancel: () => void; onEdit: () => void; onModifyWeighment: (weighment: Weighment) => void;
  onPrintReceipt: () => void; onPrintWeighment: (weighment: Weighment) => void; onRefresh: () => void;
}) {
  if (loading) return <Card><CardContent><CircularProgress /></CardContent></Card>;
  if (!purchase) return <Alert severity="info">Select a purchase to view its workflow.</Alert>;
  const actionButton = purchase.status === 'DRAFT' ? ['arrive', 'Mark vehicle arrived']
    : purchase.status === 'VEHICLE_ARRIVED' ? ['weighments', 'Record first weighment']
      : purchase.status === 'FIRST_WEIGHMENT_DONE' ? ['quality-inspections', 'Record quality inspection']
        : purchase.status === 'ACCEPTED' ? ['unload', 'Record unloading']
          : purchase.status === 'UNLOADED' ? ['weighments', 'Record second weighment']
            : purchase.status === 'SECOND_WEIGHMENT_DONE' ? ['complete', 'Complete & receive stock'] : null;
  const handleAction = () => {
    if (actionButton) onAction(actionButton[0] as WorkflowAction);
  };
  return (
    <Card>
      <CardContent>
        <Stack spacing={2}>
          <Box display="flex" justifyContent="space-between" alignItems="flex-start" gap={2}>
            <Box><Typography variant="h2">{purchase.purchaseNumber}</Typography>
              <Typography color="text.secondary">{purchase.purchaseDate} · {purchase.supplierName} · {purchase.vehicleNumber}</Typography></Box>
            <Stack direction="row" spacing={1} flexWrap="wrap" justifyContent="flex-end">
              <Chip color={statusColor(purchase.status)} label={purchase.status.replaceAll('_', ' ')} />
              <Button size="small" aria-label="Refresh purchase" onClick={onRefresh}><RefreshRounded /></Button>
              <Button size="small" startIcon={<PrintRounded />} onClick={onPrintReceipt}>View 80 mm receipt</Button>
            </Stack>
          </Box>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
            <Metric label="Expected" value={quantity(purchase.expectedQuantityKg)} />
            <Metric label="Gross" value={weighmentQuantity(purchase.grossWeightKg)} />
            <Metric label="Tare" value={weighmentQuantity(purchase.tareWeightKg)} />
            <Metric label="Net" value={weighmentQuantity(purchase.netWeightKg)} />
            <Metric label="Supplier payable" value={money(purchase.payableAmount)} />
            {purchase.brokerCommissionAmount != null && <Metric label="Broker commission (separate)"
              value={money(purchase.brokerCommissionAmount)} />}
          </Stack>
          {purchase.brokerName && <Alert severity="info">
            Paddy price is payable to {purchase.supplierName}; broker commission is separately payable to {purchase.brokerName}
            {purchase.brokerCommissionStatus ? ` (${purchase.brokerCommissionStatus.toLowerCase()}).` : '.'}
          </Alert>}
          <Box display="flex" gap={1} flexWrap="wrap">
            {canStartAction && actionButton && <Button variant="contained" onClick={handleAction}>
              {actionButton[1]}
            </Button>}
            {purchase.status === 'DRAFT' && canEdit && <Button variant="outlined" onClick={onEdit}>Edit draft</Button>}
            {purchase.status === 'QUALITY_INSPECTED' && canStartAction && <>
              <Button variant="contained" color="success" onClick={() => onAction('accept')}>Accept paddy</Button>
              <Button variant="outlined" color="error" onClick={() => onAction('reject')}>Reject paddy</Button>
            </>}
            {canCancel && !['COMPLETED', 'CANCELLED'].includes(purchase.status)
              && <Button color="error" variant="outlined" onClick={onCancel}>Cancel purchase</Button>}
            {!canCreate && purchase.status === 'DRAFT' && <Typography color="text.secondary" variant="body2">
              You can view this draft but do not have permission to advance it.
            </Typography>}
          </Box>
          <Divider />
          <Typography variant="h3">Weighments</Typography>
          {purchase.weighments.length ? <Table size="small"><TableHead><TableRow>
            <TableCell>Weighment</TableCell><TableCell>Vehicle state</TableCell><TableCell>Weight</TableCell>
            <TableCell>Recorded / operator</TableCell><TableCell>Slip</TableCell>
            {canModifyWeighment && purchase.status === 'SECOND_WEIGHMENT_DONE' && <TableCell>Actions</TableCell>}
          </TableRow></TableHead><TableBody>{purchase.weighments.map((weight) => <TableRow key={weight.id}>
            <TableCell>{weight.weighmentNumber}</TableCell><TableCell>{weight.weightType}</TableCell>
            <TableCell>{weighmentQuantity(weight.weightKg)}</TableCell>
            <TableCell>{businessDateTime(weight.weighedAt)} · {weight.operatorName}</TableCell>
            <TableCell><Button size="small" startIcon={<PrintRounded />} onClick={() => onPrintWeighment(weight)}>View weighment slip</Button></TableCell>
            {canModifyWeighment && purchase.status === 'SECOND_WEIGHMENT_DONE'
              && <TableCell><Button size="small" onClick={() => onModifyWeighment(weight)}>Edit weight</Button></TableCell>}
          </TableRow>)}</TableBody></Table> : <Typography color="text.secondary">No vehicle weight recorded yet.</Typography>}
          {purchase.weighments.some((weight) => weight.tareWarning)
            && <Alert severity="warning">This vehicle’s empty tare differs from its previous completed tare by more than the configured threshold.</Alert>}
          {purchase.qualityInspection && <Alert severity={purchase.qualityInspection.decision === 'REJECT' ? 'error'
            : purchase.qualityInspection.decision === 'ACCEPT' ? 'success' : 'info'}>
            Quality {purchase.qualityInspection.decision === 'PENDING'
              ? 'inspection recorded; accept or reject this paddy' : purchase.qualityInspection.decision.toLowerCase()}
            : moisture {purchase.qualityInspection.moisturePercent}%,
            foreign material {purchase.qualityInspection.foreignMaterialPercent}%, damaged grain {purchase.qualityInspection.damagedGrainPercent}%.
            {purchase.qualityInspection.matchedRules === '[]' ? ' No deduction rules matched; no quality deduction applied.' :
              ` Matched rules: ${purchase.qualityInspection.matchedRules}`}
          </Alert>}
          {purchase.status === 'REJECTED' && <Alert severity="error">Rejected: {purchase.rejectionReason}</Alert>}
          {purchase.lots.length > 0 && <>
            <Typography variant="h3">Paddy lots and stock receipt</Typography>
            <Table size="small"><TableHead><TableRow>
              <TableCell>Lot</TableCell><TableCell>Variety</TableCell><TableCell>Warehouse</TableCell>
              <TableCell align="right">Received</TableCell><TableCell align="right">Available</TableCell>
            </TableRow></TableHead><TableBody>{purchase.lots.map((lot) => <TableRow key={lot.id}>
              <TableCell>{lot.lotNumber}</TableCell><TableCell>{lot.varietyName}</TableCell>
              <TableCell>{lot.warehouseName}</TableCell><TableCell align="right">{quantity(lot.receivedQuantityKg)}</TableCell>
              <TableCell align="right">{quantity(lot.availableQuantityKg)}</TableCell>
            </TableRow>)}</TableBody></Table>
          </>}
          {purchase.payableAmount != null && <Alert severity="success">
            Payable breakdown: base {money(purchase.baseAmount)} + net charges {money(purchase.chargeAmount)}
            {' '}− deductions {money(purchase.deductionAmount)} = <strong>{money(purchase.payableAmount)}</strong>.
          </Alert>}
          {purchase.brokerCommissionAmount != null && <Alert severity="info">
            Broker commission: {purchase.brokerCommissionBasis?.replaceAll('_', ' ')} at {purchase.brokerCommissionRate}
            {' '}on {commissionBase(purchase.brokerCommissionBasis, purchase.brokerCommissionBase)}
            {' '}= <strong>{money(purchase.brokerCommissionAmount)}</strong> payable separately to {purchase.brokerName}.
          </Alert>}
          {purchase.charges.length > 0 && <Typography variant="body2" color="text.secondary">
            Charges: {purchase.charges.map((charge) => `${charge.name} ${money(charge.amount)} (${charge.borneBy.toLowerCase()} borne)`).join(' · ')}
          </Typography>}
        </Stack>
      </CardContent>
    </Card>
  );
}

function WeighbridgeTableRow({ row, onOpen }: { row: WeighbridgeRow; onOpen: () => void }) {
  const reading = (
    type: string | null, weight: number | null, time: string | null, operator: string | null, remarks: string | null,
  ) => (
    type && weight != null
      ? <Stack spacing={0.25}>
        <Typography variant="body2">{type}: {weighmentQuantity(weight)}</Typography>
        <Typography variant="caption" color="text.secondary">
          {time ? businessDateTime(time) : ''}{operator ? ` · ${operator}` : ''}
        </Typography>
        {remarks && <Typography variant="caption" color="text.secondary">{remarks}</Typography>}
      </Stack>
      : <Typography color="text.secondary">Pending</Typography>
  );
  return (
    <TableRow hover onClick={onOpen} sx={{ cursor: 'pointer' }}>
      <TableCell>{row.purchaseNumber}<Typography variant="caption" display="block">{row.purchaseDate}</Typography></TableCell>
      <TableCell>{row.vehicleNumber}<Typography variant="caption" display="block">{row.supplierName} ({row.supplierCode})</Typography></TableCell>
      <TableCell>{reading(row.firstWeightType, row.firstWeightKg, row.firstWeighedAt, row.firstOperator, row.firstRemarks)}</TableCell>
      <TableCell>{reading(row.secondWeightType, row.secondWeightKg, row.secondWeighedAt, row.secondOperator, row.secondRemarks)}</TableCell>
      <TableCell>{weighmentQuantity(row.grossWeightKg)}</TableCell>
      <TableCell>{weighmentQuantity(row.tareWeightKg)}</TableCell>
      <TableCell>{weighmentQuantity(row.netWeightKg)}</TableCell>
      <TableCell><Chip size="small" color={statusColor(row.status)} label={row.status.replaceAll('_', ' ')} /></TableCell>
    </TableRow>
  );
}

function BrokerCommissionTableRow({ row }: { row: BrokerCommissionRow }) {
  return (
    <TableRow>
      <TableCell>{row.purchaseNumber}<Typography variant="caption" display="block">{row.purchaseDate}</Typography></TableCell>
      <TableCell>{row.brokerName} ({row.brokerCode})</TableCell>
      <TableCell>{row.supplierName}</TableCell>
      <TableCell>{row.vehicleNumber}</TableCell>
      <TableCell>{row.commissionRate} · {row.commissionBasis.replaceAll('_', ' ')}</TableCell>
      <TableCell align="right">{commissionBase(row.commissionBasis, row.calculationBase)}</TableCell>
      <TableCell align="right">{money(row.commissionAmount)}</TableCell>
      <TableCell><Chip size="small" color={row.status === 'PAYABLE' ? 'warning' : 'success'} label={row.status} /></TableCell>
    </TableRow>
  );
}

function Metric({ label, value }: { label: string; value: string }) {
  return <Box sx={{ flex: 1, p: 1.5, border: '1px solid', borderColor: 'divider', borderRadius: 2 }}>
    <Typography variant="caption" color="text.secondary">{label}</Typography>
    <Typography fontWeight={700}>{value}</Typography>
  </Box>;
}

function actionTitle(action: WorkflowAction | null) {
  switch (action) {
    case 'arrive': return 'Mark vehicle arrived';
    case 'weighments': return 'Record vehicle weighment';
    case 'quality-inspections': return 'Paddy quality inspection';
    case 'accept': return 'Accept inspected paddy';
    case 'reject': return 'Reject inspected paddy';
    case 'unload': return 'Record paddy unloading';
    case 'complete': return 'Complete purchase and receive stock';
    case 'cancel': return 'Cancel purchase';
    default: return '';
  }
}
