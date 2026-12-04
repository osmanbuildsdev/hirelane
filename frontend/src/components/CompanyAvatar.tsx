import { cn } from '@/lib/cn'

const TINTS = [
  'bg-[#E8EDF5] text-[#2E4466]',
  'bg-[#F3EBDD] text-[#6A4A17]',
  'bg-[#E4EFE8] text-[#24533B]',
  'bg-[#F4E6E4] text-[#7A3229]',
  'bg-[#ECEAF3] text-[#453C66]',
]

/** Stable muted tint per company name, so a company keeps its colour everywhere. */
function tintFor(name: string) {
  let h = 0
  for (const ch of name) h = (h * 31 + ch.charCodeAt(0)) >>> 0
  return TINTS[h % TINTS.length]
}

export function CompanyAvatar({ name, size = 28, className }: { name: string; size?: number; className?: string }) {
  return (
    <span
      aria-hidden="true"
      className={cn('flex shrink-0 items-center justify-center rounded-control font-semibold', tintFor(name), className)}
      style={{ width: size, height: size, fontSize: Math.round(size * 0.42) }}
    >
      {name.trim().charAt(0).toUpperCase() || '?'}
    </span>
  )
}
