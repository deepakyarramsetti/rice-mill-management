import { Alert, Box, Card, CardContent, Chip, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { format, parseISO } from 'date-fns';
import { http } from '../../api/http';

interface DashboardOverview {
  businessDate: string;
  timezone: string;
  phase: string;
  availableModules: string[];
}

interface ApiResponse<T> {
  success: boolean;
  data: T;
}

async function loadOverview(): Promise<DashboardOverview> {
  const { data } = await http.get<ApiResponse<DashboardOverview>>('/dashboard/overview');
  return data.data;
}

export default function DashboardPage() {
  const overview = useQuery({ queryKey: ['dashboard', 'overview'], queryFn: loadOverview });

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: { xs: 'flex-start', sm: 'center' }, gap: 2, flexWrap: 'wrap' }}>
        <Box>
          <Typography variant="h1">Good day</Typography>
          <Typography color="text.secondary" sx={{ mt: 0.75 }}>Your mill operations workspace at a glance.</Typography>
        </Box>
        {overview.data && <Chip color="success" variant="outlined" label={format(parseISO(overview.data.businessDate), 'dd-MMM-yyyy')} />}
      </Box>
      {overview.isError && <Alert severity="error">Dashboard data could not be loaded. Check the API connection and try again.</Alert>}
      <Card>
        <CardContent sx={{ p: { xs: 2.5, sm: 3.5 } }}>
          <Typography variant="h3">Operations dashboard</Typography>
          <Typography color="text.secondary" sx={{ mt: 1, maxWidth: 700, lineHeight: 1.7 }}>
            This workspace is being brought online in phases. Operational totals and trends will appear here as transactional modules are enabled; no sample figures are shown.
          </Typography>
          {overview.data && (
            <Box sx={{ mt: 3, display: 'flex', gap: 1, flexWrap: 'wrap' }}>
              {overview.data.availableModules.map((module) => <Chip key={module} size="small" label={module} />)}
              <Typography variant="caption" color="text.secondary" sx={{ alignSelf: 'center' }}>
                Business timezone: {overview.data.timezone}
              </Typography>
            </Box>
          )}
          {overview.isLoading && <Typography sx={{ mt: 2 }} variant="body2" color="text.secondary">Loading workspace information…</Typography>}
        </CardContent>
      </Card>
    </Stack>
  );
}
