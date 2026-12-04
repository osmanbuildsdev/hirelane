import {
  closestCorners,
  DndContext,
  DragOverlay,
  KeyboardSensor,
  PointerSensor,
  useDroppable,
  useSensor,
  useSensors,
  type DragEndEvent,
  type DragOverEvent,
  type DragStartEvent,
} from '@dnd-kit/core'
import { arrayMove, SortableContext, sortableKeyboardCoordinates, useSortable, verticalListSortingStrategy } from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import { Clock, Plus, Search } from 'lucide-react'
import { useMemo, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { CompanyAvatar } from '@/components/CompanyAvatar'
import { PageHeader } from '@/components/layout/PageHeader'
import { ViewSwitch } from '@/components/layout/ViewSwitch'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Kbd } from '@/components/ui/kbd'
import { StatusDot } from '@/components/ui/status-dot'
import { ApplicationDrawer } from '@/features/applications/ApplicationDrawer'
import { daysSince, groupByStatus, needsFollowUp, type Columns } from '@/features/applications/board-utils'
import { NewApplicationDialog } from '@/features/applications/NewApplicationDialog'
import { useBoard, useMoveApplication } from '@/features/applications/queries'
import { ACTIVE_STATUSES, CLOSED_STATUSES, STATUSES, type Application, type ApplicationStatus } from '@/features/applications/types'
import { useOpenApplication } from '@/features/applications/useOpenApplication'
import { useMe } from '@/features/auth/useMe'
import { cn } from '@/lib/cn'
import { useHotkey } from '@/lib/useHotkey'

const isStatus = (id: unknown): id is ApplicationStatus => STATUSES.includes(id as ApplicationStatus)

function findColumn(columns: Columns, id: string | number): ApplicationStatus | undefined {
  if (isStatus(id)) return id
  return STATUSES.find((s) => columns[s].some((a) => a.id === id))
}

function CardBody({ app, followUpDays, lifted }: { app: Application; followUpDays: number; lifted?: boolean }) {
  const { t } = useTranslation()
  const waiting = needsFollowUp(app, followUpDays)
  return (
    <div
      className={cn(
        'flex flex-col gap-2.5 rounded-card border border-line bg-white p-3 text-left',
        lifted && 'rotate-[1.2deg] border-[#CBC7BE] shadow-[0_10px_28px_rgba(28,27,25,.14)]',
      )}
    >
      <div className="flex items-start gap-2.5">
        <CompanyAvatar name={app.company.name} />
        <div className="flex min-w-0 flex-col gap-0.5">
          <span className="leading-tight font-medium">{app.title}</span>
          <span className="truncate text-[13px] text-muted">{app.company.name}</span>
        </div>
      </div>
      <div className="flex items-center gap-1.5">
        {app.source && <Badge>{t(`source.${app.source}`)}</Badge>}
        <span className="ml-auto text-xs text-muted" title={app.lastActivityAt}>
          {t('time.days', { count: daysSince(app.createdAt) })}
        </span>
      </div>
      {waiting && (
        <div className="flex items-center gap-1.5 border-t border-[#F1ECE0] pt-2 text-xs text-warn-ink">
          <Clock size={13} strokeWidth={1.6} aria-hidden="true" />
          {t('board.followUp', { count: daysSince(app.lastActivityAt) })}
        </div>
      )}
    </div>
  )
}

function SortableCard({ app, followUpDays, disabled, onOpen }: { app: Application; followUpDays: number; disabled: boolean; onOpen: () => void }) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({ id: app.id, disabled })
  return (
    <button
      ref={setNodeRef}
      type="button"
      onClick={onOpen}
      style={{ transform: CSS.Transform.toString(transform), transition }}
      className={cn('block w-full cursor-pointer rounded-card text-inherit hover:[&>div]:border-[#CBC7BE]', isDragging && 'opacity-40')}
      aria-label={`${app.title}, ${app.company.name}`}
      {...attributes}
      {...listeners}
    >
      <CardBody app={app} followUpDays={followUpDays} />
    </button>
  )
}

function Column({
  status,
  apps,
  followUpDays,
  dragDisabled,
  onOpen,
  onAdd,
}: {
  status: ApplicationStatus
  apps: Application[]
  followUpDays: number
  dragDisabled: boolean
  onOpen: (id: string) => void
  onAdd: () => void
}) {
  const { t } = useTranslation()
  const { setNodeRef, isOver } = useDroppable({ id: status })
  const label = t(`status.${status}`)
  return (
    <section aria-label={label} className="flex w-[252px] shrink-0 flex-col gap-2">
      <h2 className="flex h-[30px] items-center gap-2 px-1 text-[13px] font-semibold">
        <StatusDot status={status} />
        {label}
        <span className="tabular text-xs font-medium text-muted">{apps.length}</span>
        <button
          type="button"
          onClick={onAdd}
          aria-label={`${t('board.newApplication')}: ${label}`}
          className="ml-auto flex size-[26px] cursor-pointer items-center justify-center rounded-[5px] text-muted hover:bg-[#EDEBE7] hover:text-ink"
        >
          <Plus size={14} strokeWidth={1.6} aria-hidden="true" />
        </button>
      </h2>
      <SortableContext id={status} items={apps.map((a) => a.id)} strategy={verticalListSortingStrategy}>
        <div ref={setNodeRef} className={cn('flex min-h-24 flex-col gap-2 rounded-card', isOver && apps.length === 0 && 'bg-subtle')}>
          {apps.map((app) => (
            <SortableCard key={app.id} app={app} followUpDays={followUpDays} disabled={dragDisabled} onOpen={() => onOpen(app.id)} />
          ))}
          {apps.length === 0 && (
            <div className="flex h-24 items-center justify-center rounded-card border border-dashed border-line-strong text-[13px] text-muted">
              {t('board.emptyColumn')}
            </div>
          )}
        </div>
      </SortableContext>
    </section>
  )
}

/** Closed columns stay collapsed but still accept drops. */
function CollapsedColumn({ status, count }: { status: ApplicationStatus; count: number }) {
  const { t } = useTranslation()
  const { setNodeRef, isOver } = useDroppable({ id: status })
  return (
    <div
      ref={setNodeRef}
      className={cn('flex w-11 shrink-0 flex-col items-center gap-2.5 rounded-card bg-subtle py-2.5 text-ink-2', isOver && 'outline-2 outline-accent')}
    >
      <StatusDot status={status} />
      <span className="tabular text-xs text-muted">{count}</span>
      <span className="text-[13px] font-semibold [writing-mode:vertical-rl]">{t(`status.${status}`)}</span>
    </div>
  )
}

export function BoardPage() {
  const { t } = useTranslation()
  const board = useBoard()
  const me = useMe()
  const move = useMoveApplication()
  const drawer = useOpenApplication()
  const searchRef = useRef<HTMLInputElement>(null)
  const [query, setQuery] = useState('')
  const [creating, setCreating] = useState<{ status?: ApplicationStatus } | null>(null)
  // Drag layout, tied to the board data it started from. When the cache changes (the optimistic
  // update after a drop, or a rollback) the layout no longer matches and is ignored.
  const [drag, setDrag] = useState<{ base: Application[] | undefined; columns: Columns } | null>(null)
  const dragColumns = drag && drag.base === board.data ? drag.columns : null
  const setDragColumns = (columns: Columns | null) => setDrag(columns ? { base: board.data, columns } : null)
  const [activeId, setActiveId] = useState<string | null>(null)
  const followUpDays = me.data?.settings.followUpDays ?? 7

  useHotkey('n', () => setCreating({}))
  useHotkey('/', () => searchRef.current?.focus())

  const filtering = query.trim().length > 0
  const columns = useMemo(() => {
    if (dragColumns) return dragColumns
    const q = query.trim().toLocaleLowerCase()
    const apps = board.data ?? []
    return groupByStatus(q ? apps.filter((a) => `${a.title} ${a.company.name}`.toLocaleLowerCase().includes(q)) : apps)
  }, [board.data, dragColumns, query])

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 4 } }),
    // Enter opens the card; Space picks it up.
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates, keyboardCodes: { start: ['Space'], cancel: ['Escape'], end: ['Space', 'Enter'] } }),
  )

  const onDragStart = ({ active }: DragStartEvent) => {
    setActiveId(String(active.id))
    setDragColumns(groupByStatus(board.data ?? []))
  }

  // Moving between columns while dragging: re-home the card so the target column makes room.
  const onDragOver = ({ active, over }: DragOverEvent) => {
    if (!over || !dragColumns) return
    const from = findColumn(dragColumns, active.id)
    const to = findColumn(dragColumns, over.id)
    if (!from || !to || from === to) return
    const card = dragColumns[from].find((a) => a.id === active.id)!
    const target = dragColumns[to]
    const overIndex = target.findIndex((a) => a.id === over.id)
    const index = overIndex < 0 ? target.length : overIndex
    setDragColumns({
      ...dragColumns,
      [from]: dragColumns[from].filter((a) => a.id !== active.id),
      [to]: [...target.slice(0, index), card, ...target.slice(index)],
    })
  }

  const onDragEnd = ({ active, over }: DragEndEvent) => {
    setActiveId(null)
    const original = board.data?.find((a) => a.id === active.id)
    if (!over || !dragColumns || !original) return setDragColumns(null)
    const to = findColumn(dragColumns, over.id)
    if (!to) return setDragColumns(null)
    let column = dragColumns[to]
    const oldIndex = column.findIndex((a) => a.id === active.id)
    const overIndex = column.findIndex((a) => a.id === over.id)
    if (overIndex >= 0 && oldIndex !== overIndex) column = arrayMove(column, oldIndex, overIndex)
    const position = column.findIndex((a) => a.id === active.id)
    if (to === original.status && position === original.boardPosition) return setDragColumns(null)
    setDragColumns({ ...dragColumns, [to]: column })
    move.mutate({ id: original.id, status: to, position })
  }

  const active = activeId ? board.data?.find((a) => a.id === activeId) : undefined
  const isEmpty = board.isSuccess && board.data.length === 0

  return (
    <>
      <PageHeader title={t('board.title')} start={<ViewSwitch />}>
        <label className="flex h-[34px] min-w-44 flex-[0_1_280px] items-center gap-2 rounded-control border border-line-strong bg-canvas pr-2 pl-2.5 text-muted">
          <Search size={15} strokeWidth={1.5} aria-hidden="true" />
          <input
            ref={searchRef}
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => e.key === 'Escape' && (setQuery(''), e.currentTarget.blur())}
            aria-label={t('board.search')}
            placeholder={t('board.search')}
            className="min-w-0 flex-1 bg-transparent text-ink outline-none placeholder:text-muted"
          />
          <Kbd>/</Kbd>
        </label>
        <Button variant="primary" onClick={() => setCreating({})}>
          <Plus size={14} strokeWidth={1.8} aria-hidden="true" />
          {t('board.newApplication')}
          <Kbd className="border-white/40 bg-transparent text-white/90">N</Kbd>
        </Button>
      </PageHeader>

      {move.isError && (
        <p role="alert" className="border-b border-[#F0E2C2] bg-[#FDF7EA] px-6 py-2 text-[13px] text-[#5C3B00]">
          {t('board.moveFailed')}
        </p>
      )}
      {board.isError && (
        <p role="alert" className="px-6 py-4 text-danger">
          {t('board.loadFailed')}
        </p>
      )}

      <DndContext sensors={sensors} collisionDetection={closestCorners} onDragStart={onDragStart} onDragOver={onDragOver} onDragEnd={onDragEnd} onDragCancel={() => (setActiveId(null), setDragColumns(null))}>
        <div className="flex flex-1 items-start gap-3 overflow-x-auto bg-canvas px-6 pt-4 pb-6" aria-busy={board.isPending}>
          {ACTIVE_STATUSES.map((status) => (
            <Column
              key={status}
              status={status}
              apps={columns[status]}
              followUpDays={followUpDays}
              dragDisabled={filtering}
              onOpen={drawer.open}
              onAdd={() => setCreating({ status })}
            />
          ))}
          {CLOSED_STATUSES.map((status) => (
            <CollapsedColumn key={status} status={status} count={columns[status].length} />
          ))}
          {isEmpty && (
            <div className="ml-6 max-w-xs self-center">
              <p className="font-medium">{t('board.emptyTitle')}</p>
              <p className="mt-1 text-muted">{t('board.emptyBody')}</p>
            </div>
          )}
        </div>
        <DragOverlay dropAnimation={null}>{active && <CardBody app={active} followUpDays={followUpDays} lifted />}</DragOverlay>
      </DndContext>

      <NewApplicationDialog open={creating !== null} initialStatus={creating?.status} onClose={() => setCreating(null)} />
      <ApplicationDrawer id={drawer.id} onClose={drawer.close} />
    </>
  )
}
