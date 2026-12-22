import { useMutation } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { api } from '@/api/client'
import { Button } from '@/components/ui/button'
import { useFormError } from '@/features/auth/useFormError'

type PairingCode = { code: string; expiresAt: string }

function secondsLeft(expiresAt: string) {
  return Math.max(0, Math.round((new Date(expiresAt).getTime() - Date.now()) / 1000))
}

/** Shows a one-time code the extension signs in with, so nobody types a password there. */
export function ConnectExtension() {
  const { t } = useTranslation()
  const formError = useFormError()
  const create = useMutation({ mutationFn: () => api<PairingCode>('/extension/pairing-codes', { method: 'POST' }) })
  const [left, setLeft] = useState(0)
  const pairing = create.data

  useEffect(() => {
    if (!pairing) return
    const tick = () => setLeft(secondsLeft(pairing.expiresAt))
    tick()
    const timer = setInterval(tick, 1000)
    return () => clearInterval(timer)
  }, [pairing])

  const live = pairing && left > 0
  const pretty = pairing ? `${pairing.code.slice(0, 3)} ${pairing.code.slice(3)}` : ''
  const minutes = `${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}`

  return (
    <div className="flex flex-col gap-2">
      {live ? (
        <div className="flex flex-col gap-2 rounded-card border border-line bg-canvas px-4 py-3">
          <p className="m-0 text-[13px] text-ink-2">{t('settings.pairInstructions')}</p>
          <p className="tabular m-0 text-[28px] font-semibold tracking-[0.2em]" aria-label={t('settings.pairCodeLabel', { code: pairing.code })}>
            {pretty}
          </p>
          <p role="timer" className="m-0 text-[13px] text-muted">
            {t('settings.pairExpires', { time: minutes })}
          </p>
        </div>
      ) : (
        pairing && <p className="m-0 text-[13px] text-muted">{t('settings.pairExpired')}</p>
      )}
      <div className="flex items-center gap-3">
        <Button size="sm" variant={live ? 'secondary' : 'primary'} disabled={create.isPending} onClick={() => create.mutate()}>
          {pairing ? t('settings.pairNewCode') : t('settings.pairConnect')}
        </Button>
        {create.isError && (
          <span role="alert" className="text-[13px] text-danger">
            {formError(create.error)}
          </span>
        )}
      </div>
    </div>
  )
}
