import { api, type TokenResponse } from '@/api/client'
import { useAuthStore } from './store'

export type AiProvider = 'OLLAMA' | 'GEMINI' | 'OPENAI' | 'NONE'

export type Me = {
  id: string
  email: string
  fullName: string | null
  locale: 'en' | 'tr'
  createdAt: string
  settings: { followUpDays: number; emailNotifications: boolean; aiProvider: AiProvider }
}

export async function login(email: string, password: string) {
  const tokens = await api<TokenResponse>('/auth/login', { method: 'POST', body: { email, password }, auth: false })
  useAuthStore.getState().setTokens(tokens)
}

export async function register(input: { email: string; password: string; fullName?: string; locale: string }) {
  const tokens = await api<TokenResponse>('/auth/register', { method: 'POST', body: input, auth: false })
  useAuthStore.getState().setTokens(tokens)
}

export async function logout() {
  const { refreshToken, clear } = useAuthStore.getState()
  try {
    if (refreshToken) await api<void>('/auth/logout', { method: 'POST', body: { refreshToken }, auth: false })
  } finally {
    clear()
  }
}

export const fetchMe = () => api<Me>('/me')

export const updateSettings = (patch: Partial<Me['settings']> & { fullName?: string; locale?: string }) =>
  api<Me>('/me/settings', { method: 'PATCH', body: patch })
