import { zodResolver } from '@hookform/resolvers/zod';
import LockOutlined from '@mui/icons-material/LockOutlined';
import { Alert, Box, Button, Card, CardContent, CircularProgress, Stack, TextField, Typography } from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Navigate, useNavigate } from 'react-router-dom';
import { z } from 'zod';
import axios from 'axios';
import { login } from './authApi';
import { useAuthStore } from './authStore';

const schema = z.object({
  username: z.string().trim().min(1, 'Enter your username.'),
  password: z.string().min(1, 'Enter your password.'),
});

type LoginValues = z.infer<typeof schema>;

export default function LoginPage() {
  const navigate = useNavigate();
  const setSession = useAuthStore((state) => state.setSession);
  const token = useAuthStore((state) => state.accessToken);
  const mutation = useMutation({
    mutationFn: (values: LoginValues) => login(values.username, values.password),
    onSuccess: (data, values) => {
      setSession(data.accessToken, {
        username: values.username,
        displayName: data.displayName,
        permissions: data.permissions,
        passwordChangeRequired: data.passwordChangeRequired,
      });
      navigate(data.passwordChangeRequired ? '/change-password' : '/dashboard', { replace: true });
    },
  });
  const { register, handleSubmit, formState: { errors } } = useForm<LoginValues>({
    resolver: zodResolver(schema),
    defaultValues: { username: '', password: '' },
  });

  if (token) return <Navigate to="/dashboard" replace />;

  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1.1fr .9fr' } }}>
      <Box sx={{
        display: { xs: 'none', md: 'flex' }, flexDirection: 'column', justifyContent: 'space-between',
        p: { md: 6, lg: 9 }, color: 'white', bgcolor: '#143F2A',
        backgroundImage: 'radial-gradient(ellipse at 70% 20%, rgba(201,162,75,.22), transparent 38%), linear-gradient(145deg, #143F2A, #1F5C3A)',
      }}>
        <Box>
          <Typography variant="overline" sx={{ color: '#D5B66F', letterSpacing: '.18em' }}>RICE MILL OPERATIONS</Typography>
          <Typography variant="h1" sx={{ mt: 2, maxWidth: 520, fontSize: { md: 42, lg: 54 }, lineHeight: 1.12 }}>
            Every part of your mill, in rhythm.
          </Typography>
          <Typography sx={{ mt: 2.5, maxWidth: 480, color: 'rgba(255,255,255,.75)', fontSize: 17, lineHeight: 1.7 }}>
            A connected workspace for purchasing, milling, inventory, dispatch, and accounts.
          </Typography>
        </Box>
        <Typography variant="body2" sx={{ color: 'rgba(255,255,255,.62)' }}>Rice Mill ERP · Secure operations workspace</Typography>
      </Box>
      <Box sx={{ display: 'grid', placeItems: 'center', p: { xs: 2, sm: 4 }, bgcolor: 'background.default' }}>
        <Card sx={{ width: '100%', maxWidth: 440 }}>
          <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
            <Stack spacing={2.5} component="form" onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate>
              <Box>
                <Typography variant="h2">Welcome back</Typography>
                <Typography color="text.secondary" sx={{ mt: 0.75 }}>Sign in to continue to your mill workspace.</Typography>
              </Box>
              {mutation.isError && <Alert severity="error">{getLoginError(mutation.error)}</Alert>}
              <TextField label="Username" autoComplete="username" {...register('username')}
                error={Boolean(errors.username)} helperText={errors.username?.message} />
              <TextField label="Password" type="password" autoComplete="current-password" {...register('password')}
                error={Boolean(errors.password)} helperText={errors.password?.message} />
              <Button type="submit" variant="contained" size="large" startIcon={mutation.isPending ? <CircularProgress size={18} color="inherit" /> : <LockOutlined />}
                disabled={mutation.isPending}>
                {mutation.isPending ? 'Signing in…' : 'Sign in'}
              </Button>
              <Typography variant="caption" textAlign="center" color="text.secondary">
                Access is protected by your assigned role and permissions.
              </Typography>
            </Stack>
          </CardContent>
        </Card>
      </Box>
    </Box>
  );
}

function getLoginError(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message ?? 'Sign in failed. Check your credentials and connection.';
  }
  return 'Sign in failed. Please try again.';
}
