import { Clock } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { CompanyAvatar } from '@/components/CompanyAvatar'
import { PageHeader } from '@/components/layout/PageHeader'
import { ApplicationDrawer } from '@/features/applications/ApplicationDrawer'
import { useOpenApplication } from '@/features/applications/useOpenApplication'
import { useReminders } from '@/features/reminders/api'
import { cn } from '@/lib/cn'
import { useActivity, useOverview, useSources, type Activity, type Overview, type SourceStat } from './api'

const RANGES = [30, 90, null] as const
type Range = (typeof RANGES)[number]

const pct = (rate: number | null) => (rate == null ? '—' : `${Math.round(rate * 100)}%`)

function Panel({ title, subtitle, children, className }: { title: string; subtitle?: string; children: ReactNode; className?: string }) {
  return (
    <section aria-label={title} className={cn('rounded-panel border border-line bg-white', className)}>
      <div className="flex items-baseline gap-2.5 px-[18px] pt-3.5">
        <h2 className="text-sm font-semibold">{title}</h2>
        {subtitle && <span className="text-xs text-muted">{subtitle}</span>}
      </div>
      {children}
    </section>
  )
}

function Kpi({ label, value, note }: { label: string; value: string; note: ReactNode }) {
  return (
    <div className="flex flex-col gap-1.5 rounded-panel border border-line bg-white px-[18px] py-4">
      <span className="text-[13px] text-muted">{label}</span>
      <span className="tabular text-[28px] leading-tight font-medium tracking-tight">{value}</span>
      <span className="text-xs text-muted">{note}</span>
    </div>
  )
}

/** Horizontal bar with the value written beside it, never inside the color. */
function BarRow({ label, value, max, text, title }: { label: string; value: number; max: number; text: string; title: string }) {
  const width = max > 0 ? Math.max(value > 0 ? 2 : 0, (value / max) * 100) : 0
  return (
    <div className="grid grid-cols-[110px_minmax(0,1fr)_92px] items-center gap-3 text-[13px]" title={title}>
      <span className="truncate">{label}</span>
      <div className="h-[22px] overflow-hidden rounded-badge bg-sidebar">
        <div className="h-full rounded-badge bg-accent" style={{ width: `${width}%` }} />
      </div>
      <span className="tabular text-right text-ink-2">{text}</span>
    </div>
  )
}

function Funnel({ o }: { o: Overview }) {
  const { t } = useTranslation()
  const rows = [
    { key: 'sent', value: o.sent },
    { key: 'responded', value: o.responded },
    { key: 'interviews', value: o.interviews },
    { key: 'offers', value: o.offers },
  ] as const
  return (
    <div className="flex flex-col gap-3 p-[18px]">
      {rows.map((r, i) => {
        const share = i === 0 || !o.sent ? '' : ` · ${Math.round((r.value / o.sent) * 100)}%`
        return <BarRow key={r.key} label={t(`dashboard.funnel.${r.key}`)} value={r.value} max={o.sent} text={`${r.value}${share}`} title={`${t(`dashboard.funnel.${r.key}`)}: ${r.value}`} />
      })}
    </div>
  )
}

function WeeklyBars({ activity }: { activity: Activity }) {
  const { t, i18n } = useTranslation()
  const max = Math.max(1, ...activity.series.map((w) => w.sent))
  const peak = activity.series.reduce((best, w, i) => (w.sent > activity.series[best]!.sent ? i : best), 0)
  const last = activity.series.length - 1
  const fmt = new Intl.DateTimeFormat(i18n.language, { day: 'numeric', month: 'short' })
  return (
    <>
      <div className="flex h-[180px] items-end gap-2.5 px-[18px] pt-[18px]" aria-hidden="true">
        {activity.series.map((w, i) => {
          const labelled = i === peak || i === last
          return (
            <div key={w.weekStart} className="group relative flex h-full flex-1 flex-col items-center justify-end gap-1.5">
              <span className={cn('tabular text-[11px] text-muted', !labelled && 'opacity-0 group-hover:opacity-100')}>{w.sent}</span>
              <div
                className={cn('w-full max-w-9 rounded-t-badge', i === last ? 'bg-ink' : 'bg-accent')}
                style={{ height: `${(w.sent / max) * 130}px`, minHeight: 2 }}
              />
              <span className="pointer-events-none absolute -top-7 z-10 hidden rounded-control bg-ink px-2 py-1 text-[11px] whitespace-nowrap text-white group-hover:block">
                {t('dashboard.weekOf', { date: fmt.format(new Date(w.weekStart)) })}: {w.sent}
              </span>
            </div>
          )
        })}
      </div>
      <div className="mx-[18px] flex gap-2.5 border-t border-line pt-1.5 pb-4" aria-hidden="true">
        {activity.series.map((w, i) => (
          <span key={w.weekStart} className="flex-1 text-center text-[11px] text-muted">
            {i === last ? t('dashboard.thisWeek') : i % 2 === 0 ? fmt.format(new Date(w.weekStart)) : ''}
          </span>
        ))}
      </div>
      <table className="sr-only">
        <caption>{t('dashboard.perWeek')}</caption>
        <thead>
          <tr>
            <th scope="col">{t('dashboard.week')}</th>
            <th scope="col">{t('dashboard.funnel.sent')}</th>
          </tr>
        </thead>
        <tbody>
          {activity.series.map((w) => (
            <tr key={w.weekStart}>
              <td>{fmt.format(new Date(w.weekStart))}</td>
              <td>{w.sent}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  )
}

function Sources({ sources }: { sources: SourceStat[] }) {
  const { t } = useTranslation()
  if (sources.length === 0) return <p className="p-[18px] text-[13px] text-muted">{t('dashboard.noData')}</p>
  return (
    <div className="flex flex-col gap-3 p-[18px]">
      {sources.map((s) => (
        <BarRow
          key={s.source}
          label={t(`source.${s.source}`)}
          value={(s.responseRate ?? 0) * 100}
          max={100}
          text={t('dashboard.ofSent', { responded: s.responded, sent: s.sent })}
          title={`${t(`source.${s.source}`)}: ${pct(s.responseRate)}`}
        />
      ))}
    </div>
  )
}

function FollowUps() {
  const { t } = useTranslation()
  const reminders = useReminders()
  const drawer = useOpenApplication()
  const items = reminders.data ?? []
  return (
    <>
      {items.length === 0 ? (
        <p className="p-[18px] text-[13px] text-muted">{t('reminders.empty')}</p>
      ) : (
        <ul className="flex flex-col py-2">
          {items.slice(0, 5).map((r) => (
            <li key={r.id} className="flex items-center gap-3 px-[18px] py-2.5 text-[13px] [&+&]:border-t [&+&]:border-subtle">
              <CompanyAvatar name={r.companyName} size={24} />
              <button type="button" onClick={() => drawer.open(r.applicationId)} className="min-w-0 flex-1 cursor-pointer truncate text-left font-medium hover:underline">
                {r.title} · {r.companyName}
              </button>
              <span className="inline-flex shrink-0 items-center gap-1 text-warn-ink">
                <Clock size={13} aria-hidden="true" />
                {t('time.days', { count: r.daysWaiting })}
              </span>
            </li>
          ))}
          {items.length > 5 && (
            <li className="px-[18px] pt-1 text-[13px]">
              <Link to="/reminders" className="text-accent hover:underline">
                {t('dashboard.allFollowUps', { count: items.length })}
              </Link>
            </li>
          )}
        </ul>
      )}
      <ApplicationDrawer id={drawer.id} onClose={drawer.close} />
    </>
  )
}

export function DashboardPage() {
  const { t } = useTranslation()
  const [range, setRange] = useState<Range>(90)
  const overview = useOverview(range)
  const sources = useSources(range)
  const activity = useActivity(12)
  const o = overview.data

  const trend = (() => {
    if (!o || o.sentPreviousPeriod == null) return t('dashboard.allTime')
    const diff = o.sent - o.sentPreviousPeriod
    return t('dashboard.vsPrevious', { diff: diff > 0 ? `+${diff}` : String(diff), days: range })
  })()

  return (
    <>
      <PageHeader title={t('dashboard.title')}>
        <div role="group" aria-label={t('dashboard.range')} className="inline-flex gap-0.5 rounded-[7px] bg-subtle p-0.5">
          {RANGES.map((r) => (
            <button
              key={String(r)}
              type="button"
              aria-pressed={range === r}
              onClick={() => setRange(r)}
              className={cn('h-7 cursor-pointer rounded-[5px] px-2.5 text-[13px] font-medium text-ink-2', range === r && 'bg-white text-ink shadow-[0_0_0_1px_var(--color-line-strong)]')}
            >
              {r ? t('dashboard.days', { count: r }) : t('dashboard.allTime')}
            </button>
          ))}
        </div>
      </PageHeader>
      <div className="flex-1 bg-canvas">
        <div className="flex w-full max-w-[1240px] flex-col gap-4 p-6" aria-busy={overview.isPending}>
          {overview.isError && (
            <p role="alert" className="text-danger">
              {t('errors.generic')}
            </p>
          )}
          {o && o.sent === 0 && o.byStatus.SAVED === 0 ? (
            <div className="rounded-panel border border-line bg-white p-8 text-center">
              <p className="font-medium">{t('dashboard.emptyTitle')}</p>
              <p className="mt-1 text-muted">{t('dashboard.emptyBody')}</p>
            </div>
          ) : (
            o && (
              <>
                <div className="grid grid-cols-[repeat(auto-fit,minmax(220px,1fr))] gap-4">
                  <Kpi label={t('dashboard.kpi.sent')} value={String(o.sent)} note={trend} />
                  <Kpi label={t('dashboard.kpi.responseRate')} value={pct(o.responseRate)} note={t('dashboard.ofSent', { responded: o.responded, sent: o.sent })} />
                  <Kpi label={t('dashboard.kpi.interviews')} value={String(o.interviews)} note={o.sent ? t('dashboard.shareOfSent', { pct: Math.round((o.interviews / o.sent) * 100) }) : '—'} />
                  <Kpi
                    label={t('dashboard.kpi.median')}
                    value={o.medianDaysToReply == null ? '—' : t('dashboard.daysValue', { count: Math.round(o.medianDaysToReply) })}
                    note={t('dashboard.medianNote')}
                  />
                </div>
                <div className="grid grid-cols-[repeat(auto-fit,minmax(360px,1fr))] gap-4">
                  <Panel title={t('dashboard.pipeline')} subtitle={t('dashboard.pipelineSub')}>
                    <Funnel o={o} />
                  </Panel>
                  <Panel title={t('reminders.title')} subtitle={t('dashboard.followUpsSub')}>
                    <FollowUps />
                  </Panel>
                </div>
              </>
            )
          )}
          <div className="grid grid-cols-[repeat(auto-fit,minmax(360px,1fr))] gap-4">
            <Panel title={t('dashboard.perWeek')} subtitle={t('dashboard.last12')}>
              {activity.data && <WeeklyBars activity={activity.data} />}
            </Panel>
            <Panel title={t('dashboard.bySource')} subtitle={t('dashboard.bySourceSub')}>
              {sources.data && <Sources sources={sources.data} />}
            </Panel>
          </div>
        </div>
      </div>
    </>
  )
}
