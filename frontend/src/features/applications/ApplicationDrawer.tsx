import { Clock, ExternalLink, Pencil, Trash2, X } from 'lucide-react'
import { useState, type FormEvent, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { CompanyAvatar } from '@/components/CompanyAvatar'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { Select } from '@/components/ui/select'
import { StatusDot } from '@/components/ui/status-dot'
import { Textarea } from '@/components/ui/textarea'
import { ApiError } from '@/api/client'
import { MatchCard } from '@/features/ai/MatchCard'
import { useMe } from '@/features/auth/useMe'
import { useReminders, useResolveReminder, useSnoozeReminder } from '@/features/reminders/api'
import { openResumeFile } from '@/features/resumes/api'
import { useResumes } from '@/features/resumes/queries'
import { formatDate, formatDateTime, formatSalary } from '@/lib/format'
import { ApplicationForm } from './ApplicationForm'
import { daysSince, needsFollowUp } from './board-utils'
import { useAddNote, useApplication, useDeleteApplication, useEvents, useMoveApplication, useUpdateApplication } from './queries'
import { STATUSES, type Application, type ApplicationEvent, type ApplicationStatus } from './types'

/** Past the end of any column; the server and applyMove clamp it to append. */
const APPEND = 100_000

const iconBtn =
  'flex size-8 shrink-0 cursor-pointer items-center justify-center rounded-control text-ink-2 hover:bg-sidebar hover:text-ink'

function Prop({ label, children }: { label: string; children: ReactNode }) {
  return (
    <>
      <dt className="text-muted">{label}</dt>
      <dd className="m-0 min-w-0 break-words">{children}</dd>
    </>
  )
}

function Timeline({ events }: { events: ApplicationEvent[] }) {
  const { t, i18n } = useTranslation()
  const label = (e: ApplicationEvent) => {
    if (e.type === 'STATUS_CHANGED') return t('drawer.ev.STATUS_CHANGED', { from: t(`status.${e.fromStatus}`), to: t(`status.${e.toStatus}`) })
    if (e.type === 'CREATED') return t('drawer.ev.CREATED', { status: t(`status.${e.toStatus}`) })
    return t(`drawer.ev.${e.type}`)
  }
  return (
    <ol className="flex flex-col px-6 pt-4 pb-2">
      {events.map((e, i) => (
        <li key={e.id} className="flex gap-3 pb-4">
          <div className="flex w-3 shrink-0 flex-col items-center pt-[6px]">
            {e.toStatus ? <StatusDot status={e.toStatus} /> : <span className="inline-block size-[7px] rounded-full bg-status-saved" aria-hidden="true" />}
            {i < events.length - 1 && <span className="mt-1 w-px flex-1 bg-line" aria-hidden="true" />}
          </div>
          <div className="min-w-0 flex-1">
            <p className="font-medium">{label(e)}</p>
            {e.text && <p className="mt-1 whitespace-pre-wrap text-[13px] text-ink-2">{e.text}</p>}
          </div>
          <time dateTime={e.createdAt} className="shrink-0 text-xs text-muted">
            {formatDateTime(e.createdAt, i18n.language)}
          </time>
        </li>
      ))}
    </ol>
  )
}

function NoteComposer({ id }: { id: string }) {
  const { t } = useTranslation()
  const [text, setText] = useState('')
  const add = useAddNote(id)
  const submit = (e: FormEvent) => {
    e.preventDefault()
    if (!text.trim()) return
    add.mutate(text, { onSuccess: () => setText('') })
  }
  return (
    <form onSubmit={submit} className="flex flex-col gap-2 px-6 pt-2 pb-6">
      <label htmlFor="note" className="text-xs font-semibold tracking-wide text-muted uppercase">
        {t('drawer.addNote')}
      </label>
      <Textarea id="note" value={text} maxLength={5000} onChange={(e) => setText(e.target.value)} placeholder={t('drawer.notePlaceholder')} />
      <div className="flex items-center justify-end gap-3">
        {add.isError && (
          <span role="alert" className="text-[13px] text-danger">
            {t('errors.generic')}
          </span>
        )}
        <Button type="submit" variant="primary" size="sm" disabled={!text.trim() || add.isPending}>
          {t('drawer.saveNote')}
        </Button>
      </div>
    </form>
  )
}

function Details({ app, onClose }: { app: Application; onClose: () => void }) {
  const { t, i18n } = useTranslation()
  const me = useMe()
  const [editing, setEditing] = useState(false)
  const events = useEvents(app.id)
  const move = useMoveApplication()
  const update = useUpdateApplication(app.id)
  const remove = useDeleteApplication()
  const resumes = useResumes()
  const reminders = useReminders()
  const resolve = useResolveReminder()
  const snooze = useSnoozeReminder()
  const reminder = reminders.data?.find((r) => r.applicationId === app.id)
  const resume = resumes.data?.find((r) => r.id === app.resumeId)
  const followUpDays = me.data?.settings.followUpDays ?? 7
  const salary = formatSalary(app.salaryMin, app.salaryMax, app.currency, i18n.language)

  const changeStatus = (status: ApplicationStatus) => {
    // Lands at the bottom of the target column; the server clamps the index.
    if (status !== app.status) move.mutate({ id: app.id, status, position: APPEND })
  }

  const onDelete = () => {
    if (window.confirm(t('drawer.deleteConfirm'))) remove.mutate(app.id, { onSuccess: onClose })
  }

  return (
    <>
      <div className="flex items-start gap-3.5 px-6 pt-5 pb-4">
        <CompanyAvatar name={app.company.name} size={40} />
        <div className="flex min-w-0 flex-1 flex-col gap-0.5">
          <h2 className="text-lg leading-tight font-semibold">{app.title}</h2>
          <p className="truncate text-muted">{app.company.name}</p>
        </div>
        {app.jobUrl && (
          <a href={app.jobUrl} target="_blank" rel="noopener noreferrer" aria-label={t('drawer.openPosting')} title={t('drawer.openPosting')} className={iconBtn}>
            <ExternalLink size={16} strokeWidth={1.5} aria-hidden="true" />
          </a>
        )}
        <button type="button" className={iconBtn} aria-label={t('drawer.edit')} title={t('drawer.edit')} aria-pressed={editing} onClick={() => setEditing((v) => !v)}>
          <Pencil size={16} strokeWidth={1.5} aria-hidden="true" />
        </button>
        <button type="button" className={iconBtn} aria-label={t('drawer.delete')} title={t('drawer.delete')} onClick={onDelete}>
          <Trash2 size={16} strokeWidth={1.5} aria-hidden="true" />
        </button>
        <button type="button" className={iconBtn} aria-label={t('drawer.close')} onClick={onClose}>
          <X size={16} strokeWidth={1.5} aria-hidden="true" />
        </button>
      </div>

      {editing ? (
        <ApplicationForm
          application={app}
          resumes={resumes.data ?? []}
          showStatus={false}
          submitLabel={t('form.save')}
          onCancel={() => setEditing(false)}
          onSubmit={async (input) => {
            await update.mutateAsync(input)
            setEditing(false)
          }}
        />
      ) : (
        <>
          <div className="flex flex-wrap items-center gap-2 px-6 pb-4">
            <label htmlFor="drawer-status" className="sr-only">
              {t('form.status')}
            </label>
            <div className="relative">
              <StatusDot status={app.status} className="pointer-events-none absolute top-1/2 left-2.5 -translate-y-1/2" />
              <Select id="drawer-status" className="h-[30px] w-auto pr-8 pl-6 text-[13px] font-medium" value={app.status} onChange={(e) => changeStatus(e.target.value as ApplicationStatus)}>
                {STATUSES.map((s) => (
                  <option key={s} value={s}>
                    {t(`status.${s}`)}
                  </option>
                ))}
              </Select>
            </div>
          </div>

          <dl className="grid grid-cols-[120px_minmax(0,1fr)] gap-x-4 gap-y-2.5 px-6 pb-5 text-[13px]">
            {app.source && <Prop label={t('form.source')}>{t(`source.${app.source}`)}</Prop>}
            {app.workMode && <Prop label={t('form.workMode')}>{t(`workMode.${app.workMode}`)}</Prop>}
            {app.location && <Prop label={t('form.location')}>{app.location}</Prop>}
            {salary && (
              <Prop label={t('form.salary')}>
                <span className="tabular">{salary}</span>
              </Prop>
            )}
            <Prop label={t('drawer.applied')}>
              {formatDate(app.appliedAt, i18n.language)}
              {app.appliedAt && <span className="text-muted"> · {t('time.daysAgo', { count: daysSince(app.appliedAt) })}</span>}
            </Prop>
            <Prop label={t('drawer.lastActivity')}>{formatDate(app.lastActivityAt, i18n.language)}</Prop>
            {resume && (
              <Prop label={t('form.resume')}>
                <button type="button" onClick={() => void openResumeFile(resume.id)} className="cursor-pointer text-accent hover:underline">
                  {resume.label}
                </button>
              </Prop>
            )}
          </dl>

          {reminder ? (
            <div role="status" className="mx-6 mb-5 flex flex-wrap items-center gap-3 rounded-card border border-[#F0E2C2] bg-[#FDF7EA] px-3.5 py-3 text-[13px] text-[#5C3B00]">
              <Clock size={16} strokeWidth={1.5} aria-hidden="true" />
              <span className="min-w-[200px] flex-1">
                <strong className="font-semibold">{t('board.followUp', { count: reminder.daysWaiting })}.</strong> {t('reminders.banner')}
              </span>
              <Button size="sm" disabled={snooze.isPending} onClick={() => snooze.mutate({ id: reminder.id, days: 3 })}>
                {t('reminders.snooze')}
              </Button>
              <Button size="sm" disabled={resolve.isPending} onClick={() => resolve.mutate({ id: reminder.id, status: 'DONE' })}>
                {t('reminders.done')}
              </Button>
            </div>
          ) : (
            needsFollowUp(app, followUpDays) && (
              <div role="status" className="mx-6 mb-5 flex items-center gap-2.5 rounded-card border border-[#F0E2C2] bg-[#FDF7EA] px-3.5 py-3 text-[13px] text-[#5C3B00]">
                <Clock size={16} strokeWidth={1.5} aria-hidden="true" />
                {t('board.followUp', { count: daysSince(app.lastActivityAt) })}
              </div>
            )
          )}

          <MatchCard app={app} />

          {app.description && (
            <details className="mx-6 mb-5 rounded-panel border border-line">
              <summary className="cursor-pointer px-4 py-2.5 font-medium">{t('form.description')}</summary>
              <p className="max-h-72 overflow-y-auto border-t border-line px-4 py-3 text-[13px] whitespace-pre-wrap text-ink-2">{app.description}</p>
            </details>
          )}
        </>
      )}

      <h3 className="border-b border-line px-6 pb-2.5 text-[13px] font-semibold">{t('drawer.activity')}</h3>
      {events.data && <Timeline events={events.data} />}
      <NoteComposer id={app.id} />
    </>
  )
}

export function ApplicationDrawer({ id, onClose }: { id: string | null; onClose: () => void }) {
  const { t } = useTranslation()
  const app = useApplication(id)
  const notFound = app.error instanceof ApiError && app.error.status === 404
  return (
    <Dialog open={!!id} onClose={onClose} title={app.data ? `${app.data.company.name}, ${app.data.title}` : t('nav.applications')} placement="right" header={<></>}>
      {app.data ? (
        <Details app={app.data} onClose={onClose} />
      ) : notFound ? (
        <div className="flex items-start gap-3 p-6">
          <p className="flex-1">{t('drawer.notFound')}</p>
          <button type="button" className={iconBtn} aria-label={t('drawer.close')} onClick={onClose}>
            <X size={16} strokeWidth={1.5} aria-hidden="true" />
          </button>
        </div>
      ) : null}
    </Dialog>
  )
}
