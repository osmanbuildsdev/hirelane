import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useAuthStore } from './store'

export function RequireAuth({ children }: { children: ReactNode }) {
  const refreshToken = useAuthStore((s) => s.refreshToken)
  const location = useLocation()
  if (!refreshToken) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return children
}
