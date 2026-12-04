import type { ReactNode } from 'react'
import { cn } from '@/lib/cn'

export function Kbd({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <kbd
      className={cn(
        'rounded-badge border border-b-2 border-line-strong bg-white px-1.5 font-mono text-[11px] leading-4 text-ink-2',
        className,
      )}
    >
      {children}
    </kbd>
  )
}
