import { lazy, Suspense } from 'react'
import { Navigate, Outlet, Route, Routes, useParams } from 'react-router'
import { AppShell } from '@/components/layout/AppShell'
import { LoginPage } from '@/features/auth/LoginPage'
import { RegisterPage } from '@/features/auth/RegisterPage'
import { RequireAuth } from '@/features/auth/RequireAuth'

// Screens behind sign-in load on demand; the auth pages stay in the first bundle.
const BoardPage = lazy(() => import('@/features/board/BoardPage').then((m) => ({ default: m.BoardPage })))
const ApplicationsPage = lazy(() =>
  import('@/features/applications/ApplicationsPage').then((m) => ({ default: m.ApplicationsPage })),
)
const ResumesPage = lazy(() => import('@/features/resumes/ResumesPage').then((m) => ({ default: m.ResumesPage })))
const RemindersPage = lazy(() => import('@/features/reminders/RemindersPage').then((m) => ({ default: m.RemindersPage })))
const DashboardPage = lazy(() => import('@/features/dashboard/DashboardPage').then((m) => ({ default: m.DashboardPage })))
const ProfilePage = lazy(() => import('@/features/profile/ProfilePage').then((m) => ({ default: m.ProfilePage })))
const SettingsPage = lazy(() => import('@/features/settings/SettingsPage').then((m) => ({ default: m.SettingsPage })))

/** Deep links like /applications/<id> open the drawer over the table. */
function ApplicationRedirect() {
  const { id } = useParams()
  return <Navigate to={`/applications?app=${encodeURIComponent(id ?? '')}`} replace />
}

function Lazy() {
  return (
    <Suspense fallback={<div className="flex-1 bg-canvas" aria-busy="true" />}>
      <Outlet />
    </Suspense>
  )
}

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route
        element={
          <RequireAuth>
            <AppShell />
          </RequireAuth>
        }
      >
        <Route element={<Lazy />}>
          <Route index element={<BoardPage />} />
          <Route path="applications" element={<ApplicationsPage />} />
          <Route path="applications/:id" element={<ApplicationRedirect />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="resumes" element={<ResumesPage />} />
          <Route path="reminders" element={<RemindersPage />} />
          <Route path="profile" element={<ProfilePage />} />
          <Route path="settings" element={<SettingsPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
