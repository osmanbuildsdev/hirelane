import { BarChart3, Bell, Columns3, FileText, List, LogOut, SlidersHorizontal, UserRound, type LucideIcon } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { NavLink, Outlet, useNavigate } from 'react-router'
import { Logo } from '@/components/Logo'
import { useBoard } from '@/features/applications/queries'
import { logout } from '@/features/auth/api'
import { useMe } from '@/features/auth/useMe'
import { useReminders } from '@/features/reminders/api'
import { useResumes } from '@/features/resumes/queries'
import { StatusDot, type ApplicationStatus } from '@/components/ui/status-dot'
import { cn } from '@/lib/cn'

type NavItem = { to: string; label: string; icon: LucideIcon; count?: number; alert?: number }

function SideLink({ to, label, icon: Icon, count, alert }: NavItem) {
  return (
    <NavLink
      to={to}
      end={to === '/'}
      className={({ isActive }) =>
        cn(
          'flex h-[34px] items-center gap-2.5 rounded-control px-2.5 font-medium text-ink-2 hover:bg-hover hover:text-ink',
          isActive && 'bg-white text-ink shadow-[0_0_0_1px_var(--color-line-strong)] hover:bg-white',
        )
      }
    >
      <Icon size={16} strokeWidth={1.5} aria-hidden="true" />
      {label}
      {count !== undefined && <span className="tabular ml-auto text-xs text-muted">{count}</span>}
      {!!alert && (
        <span className="ml-auto inline-flex h-[18px] items-center rounded-full bg-warn-tint px-[7px] text-[11px] font-semibold text-warn-ink">{alert}</span>
      )}
    </NavLink>
  )
}

export function AppShell() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const me = useMe()
  const board = useBoard()
  const resumes = useResumes()
  const reminders = useReminders()
  const apps = board.data ?? []
  const count = (statuses: ApplicationStatus[]) => apps.filter((a) => statuses.includes(a.status)).length
  const pipeline: { status: ApplicationStatus; label: string; n: number; tab: string }[] = [
    { status: 'SAVED', label: t('status.SAVED'), n: count(['SAVED']), tab: 'active' },
    { status: 'APPLIED', label: t('status.APPLIED'), n: count(['APPLIED']), tab: 'active' },
    { status: 'INTERVIEW', label: t('status.INTERVIEW'), n: count(['INTERVIEW']), tab: 'active' },
    { status: 'OFFER', label: t('status.OFFER'), n: count(['OFFER']), tab: 'active' },
    { status: 'REJECTED', label: t('list.closed'), n: count(['REJECTED', 'WITHDRAWN']), tab: 'closed' },
  ]

  const items: NavItem[] = [
    { to: '/', label: t('nav.board'), icon: Columns3 },
    { to: '/applications', label: t('nav.applications'), icon: List, count: board.data?.length },
    { to: '/dashboard', label: t('nav.dashboard'), icon: BarChart3 },
    { to: '/resumes', label: t('nav.resumes'), icon: FileText, count: resumes.data?.length },
    { to: '/profile', label: t('nav.profile'), icon: UserRound },
    { to: '/reminders', label: t('nav.reminders'), icon: Bell, alert: reminders.data?.length },
  ]

  const initials = (me.data?.fullName ?? me.data?.email ?? '?')
    .split(/[\s@]/)
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]!.toUpperCase())
    .join('')

  return (
    <div className="flex min-h-dvh flex-wrap">
      <aside aria-label={t('nav.main')} className="flex flex-[1_1_232px] flex-col gap-0.5 border-r border-line bg-sidebar px-2.5 py-3.5 md:max-w-[232px]">
        <div className="flex items-center gap-2.5 px-2 pt-1 pb-3.5 text-[15px] font-semibold">
          <Logo />
          HirePerch
        </div>
        <nav className="flex flex-col gap-0.5">
          {items.map((item) => (
            <SideLink key={item.to} {...item} />
          ))}
        </nav>
        <h2 className="px-2.5 pt-[18px] pb-1.5 text-[11px] font-semibold tracking-[.05em] text-muted uppercase">{t('nav.pipeline')}</h2>
        <ul className="flex flex-col gap-0.5">
          {pipeline.map((p) => (
            <li key={p.status} className="flex h-[30px] items-center gap-2.5 px-2.5 text-ink-2">
              <StatusDot status={p.status} />
              {p.label}
              <span className="tabular ml-auto text-xs text-muted">{p.n}</span>
            </li>
          ))}
        </ul>
        <div className="mt-auto flex flex-col gap-0.5 border-t border-line pt-3">
          <SideLink to="/settings" label={t('nav.settings')} icon={SlidersHorizontal} />
          <div className="flex items-center gap-2.5 px-2.5 py-2">
            <span className="flex size-[26px] items-center justify-center rounded-full bg-accent-tint text-xs font-semibold text-accent-ink">
              {initials}
            </span>
            <span className="min-w-0 flex-1 truncate font-medium">{me.data?.fullName ?? me.data?.email}</span>
            <button
              type="button"
              aria-label={t('nav.signOut')}
              title={t('nav.signOut')}
              onClick={() => void logout().then(() => navigate('/login', { replace: true }))}
              className="flex size-8 cursor-pointer items-center justify-center rounded-control text-muted hover:bg-hover hover:text-ink"
            >
              <LogOut size={15} strokeWidth={1.5} aria-hidden="true" />
            </button>
          </div>
        </div>
      </aside>
      <main className="flex min-w-0 flex-[999_1_560px] flex-col bg-white">
        <Outlet />
      </main>
    </div>
  )
}
