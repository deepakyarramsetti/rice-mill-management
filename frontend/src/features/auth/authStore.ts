import { create } from 'zustand';

export interface AuthUser {
  username: string;
  displayName: string;
  permissions: string[];
  passwordChangeRequired: boolean;
}

interface AuthState {
  accessToken: string | null;
  user: AuthUser | null;
  initialized: boolean;
  setSession: (accessToken: string, user: AuthUser) => void;
  setAccessToken: (accessToken: string) => void;
  setInitialized: () => void;
  clear: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  accessToken: null,
  user: null,
  initialized: false,
  setSession: (accessToken, user) => set({ accessToken, user }),
  setAccessToken: (accessToken) => set({ accessToken }),
  setInitialized: () => set({ initialized: true }),
  clear: () => set({ accessToken: null, user: null, initialized: true }),
}));

export function usePermission(permission: string): boolean {
  return useAuthStore((state) => state.user?.permissions.includes(permission) ?? false);
}
