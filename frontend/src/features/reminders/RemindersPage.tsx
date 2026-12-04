import { Clock } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { CompanyAvatar } from '@/components/CompanyAvatar'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { ApplicationDrawer } from '@/features/applications/ApplicationDrawer'
import { useOpenApplication } from '@/features/applications/useOpenApplication'
import { useReminders, useResolveReminder, useSnoozeReminder } from './api'

export function RemindersPage() {
  const { t } = useTranslation()
  const reminders = useReminders()
  const resolve = useResolveReminder()
  const snooze = useSnoozeReminder()
  const drawer = useOpenApplication()

  return (
    <>
      <PageHeader title={t('reminders.title')} />
      <div className="w-full max-w-3xl p-6">
        {reminders.data?.length === 0 && <p className="text-muted">{t('reminders.empty')}</p>}
        {reminders.isError && (
          <p role="alert" className="text-danger">
            {t('errors.generic')}
          </p>
        )}
        <ul className="flex flex-col divide-y divide-subtle rounded-panel border border-line empty:hidden">
          {reminders.data?.map((r) => (
            <li key={r.id} className="flex flex-wrap items-center gap-3 px-4 py-3">
              <CompanyAvatar name={r.companyName} />
              <div className="min-w-[180px] flex-1">
                <button type="button" onClick={() => drawer.open(r.applicationId)} className="cursor-pointer text-left font-medium hover:underline">
                  {r.title}
                </button>
                <p className="m-0 flex items-center gap-1.5 text-[13px] text-muted">
                  {r.companyName} ·
                  <Clock size={13} strokeWidth={1.6} aria-hidden="true" className="text-warn-ink" />
                  <span className="text-warn-ink">{t('board.followUp', { count: r.daysWaiting })}</span>
                </p>
              </div>
              <Button size="sm" onClick={() => snooze.mutate({ id: r.id, days: 3 })} disabled={snooze.isPending}>
                {t('reminders.snooze')}
              </Button>
              <Button size="sm" onClick={() => resolve.mutate({ id: r.id, status: 'DONE' })}>
                {t('reminders.done')}
              </Button>
              <Button size="sm" variant="ghost" onClick={() => resolve.mutate({ id: r.id, status: 'DISMISSED' })}>
                {t('reminders.dismiss')}
              </Button>
            </li>
          ))}
        </ul>
      </div>
      <ApplicationDrawer id={drawer.id} onClose={drawer.close} />
    </>
  )
}
