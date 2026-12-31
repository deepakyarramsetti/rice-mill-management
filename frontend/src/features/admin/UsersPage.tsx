import { useEffect, useMemo, useState } from 'react';
import {
  Alert, Box, Button, Card, CardContent, Checkbox, CircularProgress, Dialog, DialogActions,
  DialogContent, DialogTitle, FormControlLabel, Stack, Table, TableBody, TableCell,
  TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import PersonAddRounded from '@mui/icons-material/PersonAddRounded';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { AdminUser } from './usersApi';
import {
  createAdminUser, deactivateAdminUser, fetchAdminUsers, fetchRoles,
  resetAdminUserPassword, updateAdminUser,
} from './usersApi';

const emptyForm = { username: '', displayName: '', password: '', roleCodes: [] as string[], active: true };

export default function UsersPage() {
  const queryClient = useQueryClient();
  const usersQuery = useQuery({ queryKey: ['admin', 'users'], queryFn: fetchAdminUsers });
  const rolesQuery = useQuery({ queryKey: ['admin', 'roles'], queryFn: fetchRoles });
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<AdminUser | null>(null);
  const [form, setForm] = useState(emptyForm);
  const [resultPassword, setResultPassword] = useState('');
  const [error, setError] = useState('');

  const users = usersQuery.data ?? [];
  const roles = rolesQuery.data ?? [];

  const closeDialog = () => {
    setDialogOpen(false);
    setEditing(null);
    setForm(emptyForm);
  };

  const openCreate = () => {
    setEditing(null);
    setForm(emptyForm);
    setResultPassword('');
    setError('');
    setDialogOpen(true);
  };

  const openEdit = (user: AdminUser) => {
    setEditing(user);
    setForm({
      username: user.username,
      displayName: user.displayName,
      password: '',
      roleCodes: [...user.roleCodes],
      active: user.active,
    });
    setResultPassword('');
    setError('');
    setDialogOpen(true);
  };

  const saveMutation = useMutation({
    mutationFn: () => editing
      ? updateAdminUser(editing.id, {
          username: form.username,
          displayName: form.displayName,
          active: form.active,
          roleCodes: form.roleCodes,
        })
      : createAdminUser({
          username: form.username,
          displayName: form.displayName,
          password: form.password,
          roleCodes: form.roleCodes,
        }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
      closeDialog();
    },
    onError: (cause) => setError(cause instanceof Error ? cause.message : 'The user could not be saved.'),
  });

  const deactivateMutation = useMutation({
    mutationFn: deactivateAdminUser,
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
    },
  });

  const resetMutation = useMutation({
    mutationFn: resetAdminUserPassword,
    onSuccess: async (result) => {
      setResultPassword(result.temporaryPassword);
      await queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
    },
  });

  const title = useMemo(() => editing ? 'Edit user' : 'Create user', [editing]);

  useEffect(() => {
    if (!dialogOpen) setError('');
  }, [dialogOpen]);

  if (usersQuery.isLoading || rolesQuery.isLoading) {
    return <Box sx={{ minHeight: 300, display: 'grid', placeItems: 'center' }}><CircularProgress /></Box>;
  }

  if (usersQuery.isError || rolesQuery.isError) {
    return <Alert severity="error">User administration data could not be loaded.</Alert>;
  }

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 2 }}>
        <Box>
          <Typography variant="h1">User management</Typography>
          <Typography color="text.secondary" sx={{ mt: 0.75 }}>Create users, assign roles, deactivate access, and reset passwords.</Typography>
        </Box>
        <Button variant="contained" startIcon={<PersonAddRounded />} onClick={openCreate}>Create user</Button>
      </Box>
      {resultPassword && <Alert severity="success">Temporary password: <strong>{resultPassword}</strong>. The user must change it at next login.</Alert>}
      {deactivateMutation.isError && <Alert severity="error">The user could not be deactivated.</Alert>}
      {resetMutation.isError && <Alert severity="error">The password could not be reset.</Alert>}
      <Card>
        <CardContent sx={{ p: 0 }}>
          <Table>
            <TableHead><TableRow>
              <TableCell>User</TableCell><TableCell>Roles</TableCell><TableCell>Status</TableCell><TableCell align="right">Actions</TableCell>
            </TableRow></TableHead>
            <TableBody>
              {users.map((user) => (
                <TableRow key={user.id}>
                  <TableCell><Typography fontWeight={650}>{user.displayName}</Typography><Typography variant="caption">{user.username}</Typography></TableCell>
                  <TableCell>{user.roleCodes.join(', ') || 'No roles'}</TableCell>
                  <TableCell>{user.active ? (user.passwordChangeRequired ? 'Active - password change required' : 'Active') : 'Inactive'}</TableCell>
                  <TableCell align="right">
                    <Stack direction="row" spacing={1} justifyContent="flex-end">
                      <Button size="small" onClick={() => openEdit(user)}>Edit</Button>
                      <Button size="small" onClick={() => resetMutation.mutate(user.id)} disabled={!user.active || resetMutation.isPending}>Reset password</Button>
                      <Button size="small" color="error" onClick={() => deactivateMutation.mutate(user.id)} disabled={!user.active || deactivateMutation.isPending}>Deactivate</Button>
                    </Stack>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
      <Dialog open={dialogOpen} onClose={closeDialog} fullWidth maxWidth="sm">
        <DialogTitle>{title}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {error && <Alert severity="error">{error}</Alert>}
            <TextField label="Username" value={form.username} onChange={(event) => setForm({ ...form, username: event.target.value })} />
            <TextField label="Display name" value={form.displayName} onChange={(event) => setForm({ ...form, displayName: event.target.value })} />
            {!editing && <TextField label="Initial password" type="password" value={form.password}
              onChange={(event) => setForm({ ...form, password: event.target.value })}
              helperText="At least 12 characters with upper, lower, number, and special character." />}
            {editing && <FormControlLabel control={<Checkbox checked={form.active}
              onChange={(event) => setForm({ ...form, active: event.target.checked })} />} label="Active" />}
            <Typography variant="subtitle2">Roles</Typography>
            {roles.map((role) => (
              <FormControlLabel key={role.code} control={<Checkbox checked={form.roleCodes.includes(role.code)}
                onChange={(event) => setForm({
                  ...form,
                  roleCodes: event.target.checked
                    ? [...form.roleCodes, role.code]
                    : form.roleCodes.filter((code) => code !== role.code),
                })} />} label={role.name} />
            ))}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={closeDialog}>Cancel</Button>
          <Button variant="contained" disabled={saveMutation.isPending} onClick={() => saveMutation.mutate()}>
            {saveMutation.isPending ? <CircularProgress size={18} /> : 'Save'}
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
