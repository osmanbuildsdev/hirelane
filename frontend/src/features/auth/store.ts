import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { TokenResponse } from '@/api/client'

type AuthState = {
  /** Kept in memory only. */
  accessToken: string | null
  /** Persisted so a reload keeps the session; rotated on every refresh. */
  refreshToken: string | null
  setTokens: (t: TokenResponse) => void
  clear: () => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      refreshToken: null,
      setTokens: (t) => set({ accessToken: t.accessToken, refreshToken: t.refreshToken }),
      clear: () => set({ accessToken: null, refreshToken: null }),
    }),
    {
      name: 'hirelane.auth',
      partialize: (s) => ({ refreshToken: s.refreshToken }),
    },
  ),
)

export const isSignedIn = () => useAuthStore.getState().refreshToken !== null
