import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Field } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { useAiStatus } from '@/features/ai/api'
import { updateSettings, type Me } from '@/features/auth/api'
import { useMe } from '@/features/auth/useMe'
import { setLanguage } from '@/i18n'
import { ConnectExtension } from './ConnectExtension'

function SettingsForm({ me }: { me: Me }) {
  const { t } = useTranslation()
  const qc = useQueryClient()
  const [fullName, setFullName] = useState(me.fullName ?? '')
  const [locale, setLocale] = useState(me.locale)
  const [followUpDays, setFollowUpDays] = useState(me.settings.followUpDays)
  const [emailNotifications, setEmailNotifications] = useState(me.settings.emailNotifications)

  const save = useMutation({
    mutationFn: updateSettings,
    onSuccess: (updated) => {
      qc.setQueryData(['me'], updated)
      setLanguage(updated.locale)
      // the follow-up window changed, so due reminders may have changed too
      void qc.invalidateQueries({ queryKey: ['reminders'] })
    },
  })

  const onSubmit = (e: FormEvent) => {
    e.preventDefault()
    save.mutate({ fullName, locale, followUpDays, emailNotifications })
  }

  return (
    <form onSubmit={onSubmit} className="flex max-w-xl flex-col gap-5">
      <Field id="fullName" label={t('auth.fullName')}>
        <Input id="fullName" value={fullName} onChange={(e) => setFullName(e.target.value)} />
      </Field>
      <Field id="locale" label={t('settings.language')}>
        <Select id="locale" value={locale} onChange={(e) => setLocale(e.target.value as Me['locale'])}>
          <option value="en">English</option>
          <option value="tr">Türkçe</option>
        </Select>
      </Field>
      <Field id="followUp" label={t('settings.followUpDays')}>
        <div className="flex items-center gap-2">
          <Input
            id="followUp"
            type="number"
            min={1}
            max={60}
            className="w-24"
            value={followUpDays}
            onChange={(e) => setFollowUpDays(Number(e.target.value))}
          />
          <span className="text-muted">{t('settings.days')}</span>
        </div>
      </Field>
      <label className="flex items-center gap-2.5">
        <input
          type="checkbox"
          className="size-4 accent-accent"
          checked={emailNotifications}
          onChange={(e) => setEmailNotifications(e.target.checked)}
        />
        {t('settings.emailNotifications')}
      </label>
      <div className="flex items-center gap-3">
        <Button type="submit" variant="primary" disabled={save.isPending}>
          {t('settings.save')}
        </Button>
        <span role="status" className="text-[13px] text-muted">
          {save.isSuccess && t('settings.saved')}
          {save.isError && t('errors.generic')}
        </span>
      </div>
    </form>
  )
}

/** Server-level configuration: shown, not edited, because it lives in the server's environment. */
function ServerInfo() {
  const { t } = useTranslation()
  const ai = useAiStatus()
  const [copied, setCopied] = useState(false)
  const origin = window.location.origin
  const copy = () => {
    void navigator.clipboard.writeText(origin).then(() => {
      setCopied(true)
      setTimeout(() => setCopied(false), 1500)
    })
  }
  return (
    <div className="flex max-w-xl flex-col gap-6 border-t border-line pt-6">
      <section className="flex flex-col gap-1.5">
        <h2 className="text-sm font-semibold">{t('settings.ai')}</h2>
        {ai.data?.enabled ? (
          <>
            <p className="tabular m-0 text-[13px]">{t('settings.aiOn', { provider: ai.data.provider, model: ai.data.model ?? 'default' })}</p>
            <p className="m-0 text-[13px] text-muted">{ai.data.local ? t('settings.aiLocal') : t('settings.aiCloud')}</p>
          </>
        ) : (
          <p className="m-0 text-[13px] text-muted">{t('settings.aiOff')}</p>
        )}
      </section>
      <section className="flex flex-col gap-1.5">
        <h2 className="text-sm font-semibold">{t('settings.extension')}</h2>
        <p className="m-0 text-[13px] text-muted">{t('settings.extensionHint')}</p>
        <div className="flex items-center gap-2">
          <code className="tabular rounded-control border border-line bg-canvas px-2.5 py-1.5 text-[13px]">{origin}</code>
          <Button size="sm" onClick={copy}>
            {copied ? t('settings.copied') : t('settings.copy')}
          </Button>
        </div>
        <ConnectExtension />
      </section>
    </div>
  )
}

export function SettingsPage() {
  const { t } = useTranslation()
  const me = useMe()
  return (
    <>
      <PageHeader title={t('settings.title')} />
      <div className="flex flex-col gap-8 p-6">
        {me.data ? <SettingsForm me={me.data} /> : me.isError ? <p role="alert">{t('errors.generic')}</p> : null}
        <ServerInfo />
      </div>
    </>
  )
}
