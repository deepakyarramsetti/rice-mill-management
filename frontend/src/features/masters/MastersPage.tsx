import { useMemo, useState } from 'react';
import type { ChangeEvent } from 'react';
import axios from 'axios';
import {
  Alert, Box, Button, Card, CardContent, Chip, CircularProgress, Dialog, DialogActions, DialogContent,
  DialogTitle, FormControl, InputLabel, MenuItem, Select, Stack, Table, TableBody, TableCell, TableContainer,
  TableHead, TablePagination, TableRow, TextField, Typography,
} from '@mui/material';
import AddRounded from '@mui/icons-material/AddRounded';
import DeleteOutlineRounded from '@mui/icons-material/DeleteOutlineRounded';
import EditRounded from '@mui/icons-material/EditRounded';
import FileUploadRounded from '@mui/icons-material/FileUploadRounded';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { http } from '../../api/http';
import { usePermission } from '../auth/authStore';
import { masterDefinitions, type MasterDefinition, type MasterField, type MasterType } from './masterConfig';

interface ApiResponse<T> { data: T }
interface ApiErrorBody { message?: string; fieldErrors?: Record<string, string> }
interface MasterRecord {
  id: number;
  type: MasterType;
  code: string;
  name: string;
  details: Record<string, unknown>;
  active: boolean;
  version: number;
}
interface MasterPageResult { items: MasterRecord[]; page: number; size: number; totalElements: number; totalPages: number }
interface MasterRequest { code: string; name: string; details: Record<string, unknown>; active: boolean; version: number }
interface ImportRow {
  rowNumber: number; balanceType: string; masterType: string; masterCode: string; errors: string[];
}
interface ImportPreview { batchId: number; rowCount: number; validRows: number; errorRows: number; rows: ImportRow[]; canCommit: boolean }
interface FormState { code: string; name: string; details: Record<string, string>; active: boolean; version: number }

const emptyForm = (): FormState => ({ code: '', name: '', details: {}, active: true, version: 0 });

async function loadMasters(type: MasterType, page: number, search: string, active: string, filterValue: string): Promise<MasterPageResult> {
  const activeFilter = active === 'all' ? undefined : active === 'active';
  const { data } = await http.get<ApiResponse<MasterPageResult>>(`/masters/${type}`, {
    params: { page, size: 10, search, active: activeFilter, filterValue: filterValue || undefined },
  });
  return data.data;
}

async function saveMaster(type: MasterType, id: number | null, form: FormState): Promise<MasterRecord> {
  const definition = masterDefinitions.find((item) => item.type === type);
  const details: Record<string, unknown> = {};
  for (const field of definition?.fields ?? []) {
    const raw = form.details[field.key]?.trim();
    if (!raw) continue;
    if (field.type === 'weights') {
      details[field.key] = raw.split(',').map((weight) => Number(weight.trim()));
    } else {
      details[field.key] = raw;
    }
  }
  const request: MasterRequest = { code: form.code, name: form.name, details, active: form.active, version: form.version };
  const response = id === null
    ? await http.post<ApiResponse<MasterRecord>>(`/masters/${type}`, request)
    : await http.put<ApiResponse<MasterRecord>>(`/masters/${type}/${id}`, request);
  return response.data.data;
}

async function removeMaster(type: MasterType, id: number): Promise<void> {
  await http.delete(`/masters/${type}/${id}`);
}

function detailsToForm(record: MasterRecord | null): FormState {
  if (!record) return emptyForm();
  const details: Record<string, string> = {};
  for (const [key, value] of Object.entries(record.details)) {
    details[key] = Array.isArray(value) ? value.join(', ') : String(value ?? '');
  }
  return { code: record.code, name: record.name, details, active: record.active, version: record.version };
}

export default function MastersPage() {
  const queryClient = useQueryClient();
  const canManage = usePermission('MASTER_DATA_MANAGE');
  const canImport = usePermission('OPENING_BALANCE_IMPORT');
  const [type, setType] = useState<MasterType>('SUPPLIER');
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [activeFilter, setActiveFilter] = useState('all');
  const [typeFilter, setTypeFilter] = useState('');
  const [formRecord, setFormRecord] = useState<MasterRecord | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [deleteRecord, setDeleteRecord] = useState<MasterRecord | null>(null);
  const [formError, setFormError] = useState('');
  const [importPreview, setImportPreview] = useState<ImportPreview | null>(null);
  const [importError, setImportError] = useState('');
  const definition = useMemo(() => masterDefinitions.find((item) => item.type === type) as MasterDefinition, [type]);
  const typeFilterField = definition.filterField
    ? definition.fields.find((item) => item.key === definition.filterField)
    : undefined;
  const masters = useQuery({
    queryKey: ['masters', type, page, search, activeFilter, typeFilter],
    queryFn: () => loadMasters(type, page, search, activeFilter, typeFilter),
  });

  const invalidateMasters = async () => {
    await queryClient.invalidateQueries({ queryKey: ['masters', type] });
  };
  const saveMutation = useMutation({
    mutationFn: () => saveMaster(type, formRecord?.id ?? null, form),
    onSuccess: async () => { setFormOpen(false); setFormError(''); await invalidateMasters(); },
    onError: (error) => setFormError(apiErrorMessage(error, 'The master could not be saved.')),
  });
  const deleteMutation = useMutation({
    mutationFn: () => deleteRecord ? removeMaster(type, deleteRecord.id) : Promise.resolve(),
    onSuccess: async () => { setDeleteRecord(null); await invalidateMasters(); },
  });
  const previewMutation = useMutation({
    mutationFn: async (file: File) => {
      const body = new FormData();
      body.append('file', file);
      const { data } = await http.post<ApiResponse<ImportPreview>>('/masters/opening-balances/import/preview', body, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      return data.data;
    },
    onSuccess: (preview) => { setImportPreview(preview); setImportError(''); },
    onError: (error) => setImportError(apiErrorMessage(error, 'The workbook could not be previewed. Use the required columns and a valid .xlsx or .xls file.')),
  });
  const commitMutation = useMutation({
    mutationFn: async () => {
      if (!importPreview) throw new Error('An import preview is required.');
      const { data } = await http.post<ApiResponse<{ importedRows: number }>>(
        `/masters/opening-balances/import/${importPreview.batchId}/commit`,
      );
      return data.data;
    },
    onSuccess: async () => {
      setImportPreview(null);
      await queryClient.invalidateQueries({ queryKey: ['masters'] });
    },
  });

  const openNew = () => {
    setFormRecord(null);
    setForm(emptyForm());
    setFormError('');
    setFormOpen(true);
  };
  const openEdit = (record: MasterRecord) => {
    setFormRecord(record);
    setForm(detailsToForm(record));
    setFormError('');
    setFormOpen(true);
  };
  const setField = (key: string, value: string) => {
    setForm((current) => ({ ...current, details: { ...current.details, [key]: value } }));
  };
  const onFileChange = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (file) {
      setImportPreview(null);
      previewMutation.mutate(file);
    }
    event.target.value = '';
  };

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box>
        <Typography variant="h1">Master data</Typography>
        <Typography color="text.secondary" sx={{ mt: 0.75 }}>
          Maintain mill setup records, with searchable, paginated lists and audited changes.
        </Typography>
      </Box>
      <Card><CardContent>
        <Stack direction={{ xs: 'column', lg: 'row' }} spacing={2} alignItems={{ lg: 'center' }}>
          <FormControl sx={{ minWidth: { xs: '100%', lg: 240 } }}>
            <InputLabel id="master-type-label">Master</InputLabel>
            <Select labelId="master-type-label" label="Master" value={type} onChange={(event) => {
              setType(event.target.value as MasterType); setPage(0); setTypeFilter('');
            }}>
              {masterDefinitions.map((item) => <MenuItem key={item.type} value={item.type}>{item.label}</MenuItem>)}
            </Select>
          </FormControl>
          <TextField label="Search code or name" value={search} onChange={(event) => {
            setSearch(event.target.value); setPage(0);
          }} />
          {typeFilterField?.options && <FormControl sx={{ minWidth: { xs: '100%', lg: 190 } }}>
            <InputLabel id="master-type-filter-label">{typeFilterField.label}</InputLabel>
            <Select labelId="master-type-filter-label" label={typeFilterField.label} value={typeFilter}
              onChange={(event) => { setTypeFilter(event.target.value); setPage(0); }}>
              <MenuItem value="">All</MenuItem>
              {typeFilterField.options.map((option) => <MenuItem key={option} value={option}>{option.replaceAll('_', ' ')}</MenuItem>)}
            </Select>
          </FormControl>}
          <FormControl sx={{ minWidth: { xs: '100%', lg: 170 } }}>
            <InputLabel id="master-active-label">Status</InputLabel>
            <Select labelId="master-active-label" label="Status" value={activeFilter} onChange={(event) => {
              setActiveFilter(event.target.value); setPage(0);
            }}>
              <MenuItem value="all">All active and inactive</MenuItem><MenuItem value="active">Active</MenuItem>
              <MenuItem value="inactive">Inactive</MenuItem>
            </Select>
          </FormControl>
          {canManage && <Button startIcon={<AddRounded />} variant="contained" onClick={openNew}>Add {definition.label.replace(/s$/, '')}</Button>}
        </Stack>
      </CardContent></Card>
      {canImport && <Card><CardContent>
        <Stack spacing={1.5}>
          <Typography variant="h3">Opening balance import</Typography>
          <Typography variant="body2" color="text.secondary">
            Upload an Excel workbook with columns: balanceType, masterType, masterCode, amount, direction,
            quantityKg, bagCount, pieces, warehouseCode. Account rows use amount and DR/CR; product stock rows use
            quantityKg and optional bagCount; packaging stock rows use pieces. Preview errors must be resolved before commit.
          </Typography>
          <Box>
            <Button component="label" variant="outlined" startIcon={previewMutation.isPending
              ? <CircularProgress size={18} /> : <FileUploadRounded />} disabled={previewMutation.isPending}>
              Select Excel workbook
              <input hidden type="file" accept=".xlsx,.xls" onChange={onFileChange} />
            </Button>
          </Box>
          {importError && <Alert severity="error">{importError}</Alert>}
          {commitMutation.isError && <Alert severity="error">The opening balances could not be committed. Reload the preview and resolve any conflicts.</Alert>}
          {commitMutation.isSuccess && <Alert severity="success">Opening balances were imported and audited.</Alert>}
          {importPreview && <Stack spacing={1}>
            <Typography variant="body2">
              Preview #{importPreview.batchId}: {importPreview.validRows} valid, {importPreview.errorRows} with errors.
            </Typography>
            <TableContainer sx={{ maxHeight: 280 }}>
              <Table size="small" stickyHeader>
                <TableHead><TableRow><TableCell>Row</TableCell><TableCell>Type</TableCell><TableCell>Master</TableCell><TableCell>Validation</TableCell></TableRow></TableHead>
                <TableBody>{importPreview.rows.map((row) => <TableRow key={row.rowNumber}>
                  <TableCell>{row.rowNumber}</TableCell><TableCell>{row.balanceType}</TableCell>
                  <TableCell>{row.masterType} / {row.masterCode}</TableCell>
                  <TableCell>{row.errors.length ? row.errors.join(' ') : <Chip size="small" color="success" label="Valid" />}</TableCell>
                </TableRow>)}</TableBody>
              </Table>
            </TableContainer>
            <Box><Button variant="contained" disabled={!importPreview.canCommit || commitMutation.isPending}
              onClick={() => commitMutation.mutate()}>
              {commitMutation.isPending ? 'Committing…' : 'Commit opening balances'}
            </Button></Box>
          </Stack>}
        </Stack>
      </CardContent></Card>}
      {masters.isError && <Alert severity="error">Master records could not be loaded. Check access and try again.</Alert>}
      {deleteMutation.isError && <Alert severity="error">The master could not be deleted. It may be referenced by an existing record.</Alert>}
      <Card>
        <TableContainer>
          <Table>
            <TableHead><TableRow><TableCell>Code</TableCell><TableCell>Name</TableCell><TableCell>Status</TableCell><TableCell>Details</TableCell>
              {canManage && <TableCell align="right">Actions</TableCell>}</TableRow></TableHead>
            <TableBody>
              {masters.isLoading && <TableRow><TableCell colSpan={canManage ? 5 : 4} align="center"><CircularProgress size={24} /></TableCell></TableRow>}
              {masters.data?.items.map((record) => <TableRow key={record.id} hover>
                <TableCell>{record.code}</TableCell><TableCell>{record.name}</TableCell>
                <TableCell><Chip size="small" label={record.active ? 'Active' : 'Inactive'} color={record.active ? 'success' : 'default'} /></TableCell>
                <TableCell>{summary(record, definition)}</TableCell>
                {canManage && <TableCell align="right">
                  <Button size="small" aria-label={`Edit ${record.name}`} startIcon={<EditRounded />} onClick={() => openEdit(record)}>Edit</Button>
                  <Button size="small" color="error" aria-label={`Delete ${record.name}`} startIcon={<DeleteOutlineRounded />}
                    onClick={() => setDeleteRecord(record)}>Delete</Button>
                </TableCell>}
              </TableRow>)}
              {masters.data?.items.length === 0 && <TableRow><TableCell colSpan={canManage ? 5 : 4} align="center">
                No {definition.label.toLowerCase()} found.
              </TableCell></TableRow>}
            </TableBody>
          </Table>
        </TableContainer>
        <TablePagination component="div" count={masters.data?.totalElements ?? 0} page={page} rowsPerPage={10}
          rowsPerPageOptions={[10]} onPageChange={(_, nextPage) => setPage(nextPage)} />
      </Card>

      <Dialog open={formOpen} onClose={() => setFormOpen(false)} fullWidth maxWidth="md">
        <DialogTitle>{formRecord ? `Edit ${definition.label.replace(/s$/, '')}` : `Add ${definition.label.replace(/s$/, '')}`}</DialogTitle>
        <DialogContent><Stack spacing={2} sx={{ pt: 1 }}>
          {formError && <Alert severity="error">{formError}</Alert>}
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
            <TextField label="Code" required value={form.code} onChange={(event) => setForm((current) => ({ ...current, code: event.target.value }))} />
            <TextField label="Name" required value={form.name} onChange={(event) => setForm((current) => ({ ...current, name: event.target.value }))} />
          </Stack>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} useFlexGap flexWrap="wrap">
            {definition.fields.map((item) => <FieldControl key={item.key} field={item}
              value={form.details[item.key] ?? ''} onChange={(value) => setField(item.key, value)} />)}
          </Stack>
          <FormControl>
            <InputLabel id="master-form-status-label">Status</InputLabel>
            <Select labelId="master-form-status-label" label="Status" value={form.active ? 'active' : 'inactive'}
              onChange={(event) => setForm((current) => ({ ...current, active: event.target.value === 'active' }))}>
              <MenuItem value="active">Active</MenuItem><MenuItem value="inactive">Inactive</MenuItem>
            </Select>
          </FormControl>
        </Stack></DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setFormOpen(false)}>Cancel</Button>
          <Button variant="contained" disabled={saveMutation.isPending} onClick={() => saveMutation.mutate()}>
            {saveMutation.isPending ? 'Saving…' : 'Save master'}
          </Button>
        </DialogActions>
      </Dialog>
      <Dialog open={Boolean(deleteRecord)} onClose={() => setDeleteRecord(null)}>
        <DialogTitle>Delete {deleteRecord?.name}?</DialogTitle>
        <DialogContent>This master will be soft-deleted and retained in the audit history.</DialogContent>
        <DialogActions><Button onClick={() => setDeleteRecord(null)}>Cancel</Button>
          <Button color="error" disabled={deleteMutation.isPending} onClick={() => deleteMutation.mutate()}>Delete</Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}

function FieldControl({ field, value, onChange }: { field: MasterField; value: string; onChange: (value: string) => void }) {
  const common = { label: field.label, value, onChange: (event: ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => onChange(event.target.value),
    helperText: field.help, sx: { flex: '1 1 260px', minWidth: { xs: '100%', sm: 240 } } };
  if (field.options) return <TextField {...common} select>
    {field.options.map((option) => <MenuItem key={option} value={option}>{option.replaceAll('_', ' ')}</MenuItem>)}
  </TextField>;
  return <TextField {...common} type={field.type === 'number' || field.type === 'date' ? field.type : 'text'}
    multiline={field.type === 'multiline'} minRows={field.type === 'multiline' ? 2 : undefined}
    inputProps={field.type === 'number' ? { min: 0, step: 'any' } : undefined} />;
}

function summary(record: MasterRecord, definition: MasterDefinition): string {
  return definition.fields.map((field) => {
    const value = record.details[field.key];
    if (value === undefined || value === null || value === '') return null;
    return `${field.label}: ${Array.isArray(value) ? value.join(', ') : String(value)}`;
  }).filter(Boolean).join(' · ') || '—';
}

function apiErrorMessage(error: unknown, fallback: string): string {
  if (!axios.isAxiosError<ApiErrorBody>(error)) return fallback;
  const fieldMessages = Object.values(error.response?.data?.fieldErrors ?? {});
  if (fieldMessages.length > 0) return fieldMessages.join(' ');
  return error.response?.data?.message ?? fallback;
}
