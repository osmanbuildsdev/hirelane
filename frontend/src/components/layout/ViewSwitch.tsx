import { useTranslation } from 'react-i18next'
import { NavLink } from 'react-router'
import { cn } from '@/lib/cn'

export function ViewSwitch() {
  const { t } = useTranslation()
  const link = ({ isActive }: { isActive: boolean }) =>
    cn(
      'inline-flex h-7 items-center rounded-[5px] px-2.5 text-[13px] font-medium text-ink-2',
      isActive && 'bg-white text-ink shadow-[0_0_0_1px_var(--color-line-strong)]',
    )
  return (
    <nav aria-label={t('nav.view')} className="inline-flex gap-0.5 rounded-[7px] bg-subtle p-0.5">
      <NavLink to="/" end className={link}>
        {t('nav.board')}
      </NavLink>
      <NavLink to="/applications" className={link}>
        {t('nav.table')}
      </NavLink>
    </nav>
  )
}
