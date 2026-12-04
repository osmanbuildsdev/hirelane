import { ArrowDown, ArrowUp, Plus, Search } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useSearchParams } from 'react-router'
import { CompanyAvatar } from '@/components/CompanyAvatar'
import { PageHeader } from '@/components/layout/PageHeader'
import { ViewSwitch } from '@/components/layout/ViewSwitch'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Kbd } from '@/components/ui/kbd'
import { Select } from '@/components/ui/select'
import { StatusDot } from '@/components/ui/status-dot'
import { useMe } from '@/features/auth/useMe'
import { cn } from '@/lib/cn'
import { formatDate } from '@/lib/format'
import { useHotkey } from '@/lib/useHotkey'
import { ApplicationDrawer } from './ApplicationDrawer'
import { daysSince, needsFollowUp } from './board-utils'
import { NewApplicationDialog } from './NewApplicationDialog'
import { useApplications } from './queries'
import { ACTIVE_STATUSES, CLOSED_STATUSES, SOURCES, type Source } from './types'
import { useOpenApplication } from './useOpenApplication'

const PAGE_SIZE = 25
const TABS = { all: undefined, active: ACTIVE_STATUSES, closed: CLOSED_STATUSES } as const
type Tab = keyof typeof TABS
type SortKey = 'company' | 'title' | 'status' | 'appliedAt' | 'lastActivityAt'

type SortState = { sortKey: SortKey; sortDir: 'asc' | 'desc'; onSort: (k: SortKey) => void }
const thClass = 'h-[38px] border-b border-line bg-canvas px-4 text-left text-xs font-medium whitespace-nowrap text-muted first:pl-6'

function SortHeader({ k, label, sortKey, sortDir, onSort }: { k: SortKey; label: string } & SortState) {
  const active = sortKey === k
  return (
    <th scope="col" aria-sort={active ? (sortDir === 'asc' ? 'ascending' : 'descending') : 'none'} className={thClass}>
      <button type="button" onClick={() => onSort(k)} className="inline-flex cursor-pointer items-center gap-1 hover:text-ink">
        {label}
        {active && (sortDir === 'asc' ? <ArrowUp size={12} aria-hidden="true" /> : <ArrowDown size={12} aria-hidden="true" />)}
      </button>
    </th>
  )
}

function PlainHeader({ label }: { label: string }) {
  return (
    <th scope="col" className={thClass}>
      {label}
    </th>
  )
}

function useDebounced<T>(value: T, ms: number) {
  const [debounced, setDebounced] = useState(value)
  useEffect(() => {
    const id = setTimeout(() => setDebounced(value), ms)
    return () => clearTimeout(id)
  }, [value, ms])
  return debounced
}

export function ApplicationsPage() {
  const { t, i18n } = useTranslation()
  const me = useMe()
  const drawer = useOpenApplication()
  const [params, setParams] = useSearchParams()
  const [creating, setCreating] = useState(false)
  const searchRef = useRef<HTMLInputElement>(null)

  // Filters live in the URL so a filtered view can be bookmarked or shared.
  const tab = (params.get('tab') as Tab | null) ?? 'all'
  const source = (params.get('source') as Source | null) ?? undefined
  const page = Number(params.get('page') ?? 0)
  const sort = params.get('sort') ?? 'lastActivityAt,desc'
  const [sortKey, sortDir] = sort.split(',') as [SortKey, 'asc' | 'desc']
  const [q, setQ] = useState(params.get('q') ?? '')
  const debouncedQ = useDebounced(q, 250)

  const update = (patch: Record<string, string | undefined>) =>
    setParams((p) => {
      for (const [k, v] of Object.entries(patch)) {
        if (v === undefined || v === '') p.delete(k)
        else p.set(k, v)
      }
      if (!('page' in patch)) p.delete('page')
      return p
    })

  useEffect(() => {
    if ((params.get('q') ?? '') !== debouncedQ) update({ q: debouncedQ })
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [debouncedQ])

  useHotkey('n', () => setCreating(true))
  useHotkey('/', () => searchRef.current?.focus())

  const list = useApplications({
    status: TABS[tab] ? [...TABS[tab]] : undefined,
    source,
    q: params.get('q') ?? undefined,
    page,
    size: PAGE_SIZE,
    sort,
  })
  const data = list.data
  const followUpDays = me.data?.settings.followUpDays ?? 7

  const sortState: SortState = {
    sortKey,
    sortDir,
    onSort: (key) => update({ sort: `${key},${sortKey === key && sortDir === 'desc' ? 'asc' : 'desc'}` }),
  }

  const from = data ? data.page * data.size + 1 : 0
  const to = data ? data.page * data.size + data.content.length : 0

  return (
    <>
      <PageHeader title={t('list.title')} start={<ViewSwitch />}>
        <label className="flex h-[34px] min-w-44 flex-[0_1_280px] items-center gap-2 rounded-control border border-line-strong bg-canvas pr-2 pl-2.5 text-muted">
          <Search size={15} strokeWidth={1.5} aria-hidden="true" />
          <input
            ref={searchRef}
            type="search"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            aria-label={t('board.search')}
            placeholder={t('board.search')}
            className="min-w-0 flex-1 bg-transparent text-ink outline-none placeholder:text-muted"
          />
          <Kbd>/</Kbd>
        </label>
        <Button variant="primary" onClick={() => setCreating(true)}>
          <Plus size={14} strokeWidth={1.8} aria-hidden="true" />
          {t('board.newApplication')}
          <Kbd className="border-white/40 bg-transparent text-white/90">N</Kbd>
        </Button>
      </PageHeader>

      <div className="flex flex-wrap items-center gap-1 border-b border-line px-6 py-2.5">
        <div role="group" aria-label={t('list.status')} className="flex gap-1">
          {(Object.keys(TABS) as Tab[]).map((k) => (
            <button
              key={k}
              type="button"
              aria-pressed={tab === k}
              onClick={() => update({ tab: k === 'all' ? undefined : k })}
              className={cn('h-[30px] cursor-pointer rounded-control px-2.5 text-[13px] font-medium text-ink-2', tab === k && 'bg-subtle text-ink')}
            >
              {t(`list.${k}`)}
            </button>
          ))}
        </div>
        <div className="flex-1" />
        <label htmlFor="source-filter" className="sr-only">
          {t('list.source')}
        </label>
        <Select id="source-filter" className="h-[30px] w-auto text-[13px]" value={source ?? ''} onChange={(e) => update({ source: e.target.value || undefined })}>
          <option value="">{t('list.allSources')}</option>
          {SOURCES.map((s) => (
            <option key={s} value={s}>
              {t(`source.${s}`)}
            </option>
          ))}
        </Select>
      </div>

      <div className="flex-1 overflow-x-auto" aria-busy={list.isFetching}>
        <table className="w-full min-w-[900px] border-collapse">
          <thead>
            <tr>
              <SortHeader {...sortState} k="company" label={t('list.company')} />
              <SortHeader {...sortState} k="title" label={t('list.role')} />
              <SortHeader {...sortState} k="status" label={t('list.status')} />
              <PlainHeader label={t('list.source')} />
              <PlainHeader label={t('list.workMode')} />
              <SortHeader {...sortState} k="appliedAt" label={t('list.applied')} />
              <SortHeader {...sortState} k="lastActivityAt" label={t('list.lastActivity')} />
            </tr>
          </thead>
          <tbody>
            {data?.content.map((app) => {
              const waiting = needsFollowUp(app, followUpDays)
              return (
                <tr key={app.id} className="text-[13px] hover:bg-canvas [&>td]:h-[52px] [&>td]:border-b [&>td]:border-subtle [&>td]:px-4 [&>td]:whitespace-nowrap">
                  <td className="pl-6!">
                    <button type="button" onClick={() => drawer.open(app.id)} className="flex cursor-pointer items-center gap-2.5 font-medium text-ink hover:underline">
                      <CompanyAvatar name={app.company.name} size={24} />
                      {app.company.name}
                    </button>
                  </td>
                  <td>{app.title}</td>
                  <td>
                    <span className="inline-flex items-center gap-[7px]">
                      <StatusDot status={app.status} />
                      {t(`status.${app.status}`)}
                    </span>
                  </td>
                  <td>{app.source ? <Badge>{t(`source.${app.source}`)}</Badge> : <span className="text-muted">—</span>}</td>
                  <td className="text-muted">{app.workMode ? t(`workMode.${app.workMode}`) : '—'}</td>
                  <td className="tabular text-muted">{formatDate(app.appliedAt, i18n.language)}</td>
                  <td className={waiting ? 'text-warn-ink' : 'text-muted'}>
                    {waiting ? t('board.followUp', { count: daysSince(app.lastActivityAt) }) : t('time.daysAgo', { count: daysSince(app.lastActivityAt) })}
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
        {data && data.content.length === 0 && <p className="px-6 py-10 text-center text-muted">{t('list.empty')}</p>}
        {list.isError && (
          <p role="alert" className="px-6 py-10 text-center text-danger">
            {t('errors.generic')}
          </p>
        )}
      </div>

      {data && data.totalElements > 0 && (
        <nav aria-label="Pagination" className="flex items-center gap-2 border-t border-line px-6 py-3 text-[13px] text-muted">
          <span>{t('list.range', { from, to, total: data.totalElements })}</span>
          <div className="flex-1" />
          <Button size="sm" disabled={page === 0} onClick={() => update({ page: String(page - 1) })}>
            {t('list.previous')}
          </Button>
          <Button size="sm" disabled={page + 1 >= data.totalPages} onClick={() => update({ page: String(page + 1) })}>
            {t('list.next')}
          </Button>
        </nav>
      )}

      <NewApplicationDialog open={creating} onClose={() => setCreating(false)} />
      <ApplicationDrawer id={drawer.id} onClose={drawer.close} />
    </>
  )
}
