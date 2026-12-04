export function formatDate(iso: string | null, locale: string) {
  if (!iso) return '—'
  return new Intl.DateTimeFormat(locale, { day: '2-digit', month: 'short', year: 'numeric' }).format(new Date(iso))
}

export function formatDateTime(iso: string, locale: string) {
  return new Intl.DateTimeFormat(locale, { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' }).format(new Date(iso))
}

export function formatSalary(min: number | null, max: number | null, currency: string | null, locale: string) {
  if (min == null && max == null) return null
  const fmt = (n: number) =>
    currency
      ? new Intl.NumberFormat(locale, { style: 'currency', currency, maximumFractionDigits: 0 }).format(n)
      : new Intl.NumberFormat(locale).format(n)
  if (min != null && max != null) return `${fmt(min)} – ${fmt(max)}`
  return fmt((min ?? max)!)
}
