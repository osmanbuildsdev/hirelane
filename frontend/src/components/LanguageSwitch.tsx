import { useTranslation } from 'react-i18next'
import { LANGUAGES, setLanguage } from '@/i18n'
import { cn } from '@/lib/cn'

export function LanguageSwitch() {
  const { i18n } = useTranslation()
  return (
    <div role="group" aria-label="Language" className="inline-flex gap-0.5 rounded-[7px] bg-subtle p-0.5">
      {LANGUAGES.map((lang) => {
        const on = i18n.resolvedLanguage === lang
        return (
          <button
            key={lang}
            type="button"
            aria-pressed={on}
            onClick={() => setLanguage(lang)}
            className={cn(
              'h-[26px] cursor-pointer rounded-[5px] px-2.5 text-xs font-medium text-ink-2',
              on && 'bg-white text-ink shadow-[0_0_0_1px_var(--color-line-strong)]',
            )}
          >
            {lang.toUpperCase()}
          </button>
        )
      })}
    </div>
  )
}
