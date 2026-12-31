import { zodResolver } from '@hookform/resolvers/zod';
import LockResetRounded from '@mui/icons-material/LockResetRounded';
import { Alert, Box, Button, Card, CardContent, CircularProgress, Stack, TextField, Typography } from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { changePassword } from './authApi';
import { useAuthStore } from './authStore';

const passwordPolicy = z.string()
  .min(12, 'Use at least 12 characters.')
  .regex(/[a-z]/, 'Include a lower-case letter.')
  .regex(/[A-Z]/, 'Include an upper-case letter.')
  .regex(/\d/, 'Include a number.')
  .regex(/[^A-Za-z0-9]/, 'Include a special character.');

const schema = z.object({
  currentPassword: z.string().min(1, 'Enter your current password.'),
  newPassword: passwordPolicy,
  confirmPassword: z.string().min(1, 'Confirm your new password.'),
}).refine((values) => values.newPassword === values.confirmPassword, {
  message: 'Passwords do not match.',
  path: ['confirmPassword'],
});

type FormValues = z.infer<typeof schema>;

export default function ChangePasswordPage() {
  const navigate = useNavigate();
  const setSession = useAuthStore((state) => state.setSession);
  const user = useAuthStore((state) => state.user);
  const mutation = useMutation({
    mutationFn: (values: FormValues) => changePassword(values.currentPassword, values.newPassword),
    onSuccess: (response) => {
      setSession(response.accessToken, {
        username: user?.username ?? '',
        displayName: response.displayName,
        permissions: response.permissions,
        passwordChangeRequired: false,
      });
      navigate('/dashboard', { replace: true });
    },
  });
  const { register, handleSubmit, formState: { errors } } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { currentPassword: '', newPassword: '', confirmPassword: '' },
  });

  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center', p: 2, bgcolor: 'background.default' }}>
      <Card sx={{ width: '100%', maxWidth: 480 }}>
        <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
          <Stack spacing={2.5} component="form" onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate>
            <Box>
              <Typography variant="h2">Set a new password</Typography>
              <Typography color="text.secondary" sx={{ mt: 1 }}>
                For account security, change the one-time bootstrap password before continuing.
              </Typography>
            </Box>
            {mutation.isError && <Alert severity="error">Password could not be changed. Verify your current password and try again.</Alert>}
            <TextField type="password" label="Current password" autoComplete="current-password" {...register('currentPassword')}
              error={Boolean(errors.currentPassword)} helperText={errors.currentPassword?.message} />
            <TextField type="password" label="New password" autoComplete="new-password" {...register('newPassword')}
              error={Boolean(errors.newPassword)} helperText={errors.newPassword?.message ?? '12+ characters with upper-case, lower-case, number, and special character.'} />
            <TextField type="password" label="Confirm new password" autoComplete="new-password" {...register('confirmPassword')}
              error={Boolean(errors.confirmPassword)} helperText={errors.confirmPassword?.message} />
            <Button type="submit" variant="contained" startIcon={mutation.isPending ? <CircularProgress size={18} color="inherit" /> : <LockResetRounded />}
              disabled={mutation.isPending}>
              {mutation.isPending ? 'Updating…' : 'Update password'}
            </Button>
          </Stack>
        </CardContent>
      </Card>
    </Box>
  );
}
