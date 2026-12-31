import { useEffect, useMemo, useState } from 'react';
import {
  Alert, Box, Button, Card, CardContent, Checkbox, CircularProgress, FormControlLabel, FormGroup,
  MenuItem, Stack, TextField, Typography,
} from '@mui/material';
import SaveRounded from '@mui/icons-material/SaveRounded';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { http } from '../../api/http';

interface ApiResponse<T> {
  data: T;
}

interface Role {
  id: number;
  code: string;
  name: string;
  permissions: string[];
}

interface Permission {
  code: string;
  description: string;
}

async function fetchRoles(): Promise<Role[]> {
  const { data } = await http.get<ApiResponse<Role[]>>('/admin/roles');
  return data.data;
}

async function fetchPermissions(): Promise<Permission[]> {
  const { data } = await http.get<ApiResponse<Permission[]>>('/admin/permissions');
  return data.data;
}

async function savePermissions(roleCode: string, permissions: string[]): Promise<Role> {
  const { data } = await http.put<ApiResponse<Role>>(`/admin/roles/${encodeURIComponent(roleCode)}/permissions`, { permissions });
  return data.data;
}

export default function RolesPage() {
  const queryClient = useQueryClient();
  const rolesQuery = useQuery({ queryKey: ['admin', 'roles'], queryFn: fetchRoles });
  const permissionsQuery = useQuery({ queryKey: ['admin', 'permissions'], queryFn: fetchPermissions });
  const [selectedCode, setSelectedCode] = useState('');
  const [selectedPermissions, setSelectedPermissions] = useState<string[]>([]);
  const selectedRole = useMemo(() => rolesQuery.data?.find((role) => role.code === selectedCode), [rolesQuery.data, selectedCode]);

  useEffect(() => {
    if (rolesQuery.data?.length && !rolesQuery.data.some((role) => role.code === selectedCode)) {
      setSelectedCode(rolesQuery.data[0].code);
    }
  }, [rolesQuery.data, selectedCode]);

  useEffect(() => {
    setSelectedPermissions(selectedRole?.permissions ?? []);
  }, [selectedRole]);

  const saveMutation = useMutation({
    mutationFn: () => savePermissions(selectedCode, selectedPermissions),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['admin', 'roles'] });
    },
  });

  const togglePermission = (code: string, checked: boolean) => {
    setSelectedPermissions((current) => checked
      ? [...new Set([...current, code])]
      : current.filter((permission) => permission !== code));
  };

  if (rolesQuery.isLoading || permissionsQuery.isLoading) {
    return <Box sx={{ minHeight: 300, display: 'grid', placeItems: 'center' }}><CircularProgress aria-label="Loading roles" /></Box>;
  }

  if (rolesQuery.isError || permissionsQuery.isError) {
    return <Alert severity="error">Role permissions could not be loaded. Check access and try again.</Alert>;
  }

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box>
        <Typography variant="h1">Users and roles</Typography>
        <Typography color="text.secondary" sx={{ mt: 0.75 }}>Review role permissions. The backend enforces every permission on each protected operation.</Typography>
      </Box>
      {saveMutation.isError && <Alert severity="error">Permission changes could not be saved. Review the selection and try again.</Alert>}
      {saveMutation.isSuccess && <Alert severity="success">Role permissions have been saved and audited.</Alert>}
      <Card>
        <CardContent sx={{ p: { xs: 2, sm: 3 } }}>
          <Stack spacing={2.5}>
            <TextField select label="Role" value={selectedCode} onChange={(event) => setSelectedCode(event.target.value)}>
              {rolesQuery.data?.map((role) => <MenuItem key={role.code} value={role.code}>{role.name}</MenuItem>)}
            </TextField>
            <Typography variant="h3">{selectedRole?.name ?? 'Role permissions'}</Typography>
            <FormGroup sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 0.5 }}>
              {permissionsQuery.data?.map((permission) => (
                <FormControlLabel key={permission.code} control={
                  <Checkbox checked={selectedPermissions.includes(permission.code)}
                    onChange={(event) => togglePermission(permission.code, event.target.checked)} />
                } label={<Box><Typography variant="body2" fontWeight={650}>{permission.code}</Typography>
                  <Typography variant="caption" color="text.secondary">{permission.description}</Typography></Box>} />
              ))}
            </FormGroup>
            <Box>
              <Button variant="contained" startIcon={saveMutation.isPending ? <CircularProgress size={18} color="inherit" /> : <SaveRounded />}
                disabled={!selectedRole || saveMutation.isPending}
                onClick={() => saveMutation.mutate()}>
                Save permissions
              </Button>
            </Box>
          </Stack>
        </CardContent>
      </Card>
    </Stack>
  );
}
