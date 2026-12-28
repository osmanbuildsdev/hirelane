import { Check } from 'lucide-react'
import type { ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { Logo } from '@/components/Logo'
import { LanguageSwitch } from '@/components/LanguageSwitch'

export function AuthLayout({ title, children }: { title: string; children: ReactNode }) {
  const { t } = useTranslation()
  return (
    <div className="flex min-h-dvh flex-col items-center bg-canvas p-6">
      <div className="flex w-full max-w-5xl justify-end">
        <LanguageSwitch />
      </div>
      <main className="flex w-full flex-1 flex-col items-center justify-center gap-6 py-10">
        <div className="flex flex-col items-center gap-3 text-center">
          <Logo size={32} />
          <h1 className="text-[22px] font-semibold tracking-tight">{title}</h1>
          <p className="text-muted">{t('app.tagline')}</p>
        </div>
        <div className="w-full max-w-[400px] rounded-dialog border border-line bg-white p-7">{children}</div>
        <ul className="flex flex-wrap justify-center gap-x-5 gap-y-2 text-[13px] text-ink-2">
          {(['selfHosted', 'localAi', 'openSource'] as const).map((k) => (
            <li key={k} className="inline-flex items-center gap-1.5">
              <Check size={14} className="text-accent" aria-hidden="true" />
              {t(`auth.points.${k}`)}
            </li>
          ))}
        </ul>
      </main>
      <footer className="flex gap-3.5 text-xs text-muted">
        <span>v0.1.0</span>
        <a className="hover:text-ink" href="https://github.com/osmanbuildsdev/hireperch">GitHub</a>
      </footer>
    </div>
  )
}
