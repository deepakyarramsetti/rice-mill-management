import { useEffect, useState } from 'react';
import {
  Alert, Box, Button, Card, CardContent, CircularProgress, MenuItem, Stack, TextField, Typography,
} from '@mui/material';
import SaveRounded from '@mui/icons-material/SaveRounded';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import axios from 'axios';
import { fetchMillSettings, updateMillSettings, type MillSettingsRequest } from './millSettingsApi';

const gstStates = [
  ['01', 'Jammu and Kashmir'], ['02', 'Himachal Pradesh'], ['03', 'Punjab'], ['04', 'Chandigarh'],
  ['05', 'Uttarakhand'], ['06', 'Haryana'], ['07', 'Delhi'], ['08', 'Rajasthan'], ['09', 'Uttar Pradesh'],
  ['10', 'Bihar'], ['11', 'Sikkim'], ['12', 'Arunachal Pradesh'], ['13', 'Nagaland'], ['14', 'Manipur'],
  ['15', 'Mizoram'], ['16', 'Tripura'], ['17', 'Meghalaya'], ['18', 'Assam'], ['19', 'West Bengal'],
  ['20', 'Jharkhand'], ['21', 'Odisha'], ['22', 'Chhattisgarh'], ['23', 'Madhya Pradesh'], ['24', 'Gujarat'],
  ['27', 'Maharashtra'], ['28', 'Andhra Pradesh'], ['29', 'Karnataka'], ['30', 'Goa'], ['31', 'Lakshadweep'],
  ['32', 'Kerala'], ['33', 'Tamil Nadu'], ['34', 'Puducherry'], ['35', 'Andaman and Nicobar Islands'],
  ['36', 'Telangana'], ['37', 'Andhra Pradesh'], ['38', 'Ladakh'],
];

export default function MillSettingsPage() {
  const client = useQueryClient();
  const settings = useQuery({ queryKey: ['admin', 'mill-settings'], queryFn: fetchMillSettings });
  const [form, setForm] = useState<MillSettingsRequest>({
    name: '', address: null, gstin: null, stateCode: null, phone: null,
    bankName: null, bankAccountNumber: null, bankIfsc: null,
  });
  const [logo, setLogo] = useState<File | null>(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    if (!settings.data) return;
    setForm({
      name: settings.data.name,
      address: settings.data.address,
      gstin: settings.data.gstin,
      stateCode: settings.data.stateCode,
      phone: settings.data.phone,
      bankName: settings.data.bankName,
      bankAccountNumber: settings.data.bankAccountNumber,
      bankIfsc: settings.data.bankIfsc,
    });
  }, [settings.data]);

  const mutation = useMutation({
    mutationFn: () => updateMillSettings(form, logo),
    onSuccess: async () => {
      setError('');
      setSuccess('Mill settings saved and audited.');
      setLogo(null);
      await client.invalidateQueries({ queryKey: ['admin', 'mill-settings'] });
    },
    onError: (cause) => {
      setSuccess('');
      setError(axios.isAxiosError<{ message?: string }>(cause)
        ? cause.response?.data?.message ?? cause.message
        : 'Mill settings could not be saved.');
    },
  });

  if (settings.isLoading) {
    return <Box sx={{ minHeight: 300, display: 'grid', placeItems: 'center' }}><CircularProgress /></Box>;
  }
  if (settings.isError) return <Alert severity="error">Mill settings could not be loaded.</Alert>;

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box>
        <Typography variant="h1">Mill settings</Typography>
        <Typography color="text.secondary" sx={{ mt: 0.75 }}>Configure the details used on printed documents.</Typography>
      </Box>
      {error && <Alert severity="error">{error}</Alert>}
      {success && <Alert severity="success">{success}</Alert>}
      <Card><CardContent>
        <Stack spacing={2}>
          {settings.data?.logoDataUrl && <Box component="img" src={settings.data.logoDataUrl} alt="Mill logo"
            sx={{ maxWidth: 180, maxHeight: 100, objectFit: 'contain' }} />}
          <TextField label="Mill name" value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} />
          <TextField label="Address" multiline minRows={3} value={form.address ?? ''}
            onChange={(event) => setForm({ ...form, address: event.target.value || null })} />
          <TextField label="Phone" value={form.phone ?? ''}
            onChange={(event) => setForm({ ...form, phone: event.target.value || null })} />
          <TextField label="GSTIN" value={form.gstin ?? ''}
            onChange={(event) => setForm({ ...form, gstin: event.target.value.toUpperCase() || null })} />
          <TextField select label="GST state" value={form.stateCode ?? ''}
            onChange={(event) => setForm({ ...form, stateCode: event.target.value || null })}>
            {gstStates.map(([code, name]) => <MenuItem key={code} value={code}>{code} - {name}</MenuItem>)}
          </TextField>
          <TextField label="Bank name" value={form.bankName ?? ''}
            onChange={(event) => setForm({ ...form, bankName: event.target.value || null })} />
          <TextField label="Bank account number" value={form.bankAccountNumber ?? ''}
            onChange={(event) => setForm({ ...form, bankAccountNumber: event.target.value || null })} />
          <TextField label="IFSC" value={form.bankIfsc ?? ''}
            onChange={(event) => setForm({ ...form, bankIfsc: event.target.value.toUpperCase() || null })} />
          <Button component="label" variant="outlined">
            Choose logo (PNG, JPEG, or WebP; max 2 MB)
            <input type="file" hidden accept="image/png,image/jpeg,image/webp"
              onChange={(event) => setLogo(event.target.files?.[0] ?? null)} />
          </Button>
          {logo && <Typography variant="caption">{logo.name}</Typography>}
          <Box>
            <Button variant="contained" startIcon={<SaveRounded />} disabled={mutation.isPending}
              onClick={() => mutation.mutate()}>
              Save mill settings
            </Button>
          </Box>
        </Stack>
      </CardContent></Card>
    </Stack>
  );
}
