import type { ReactNode } from 'react'
import { cn } from '@/lib/cn'

export function Badge({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <span className={cn('inline-flex h-5 items-center gap-1.5 whitespace-nowrap rounded-badge bg-subtle px-[7px] text-xs font-medium text-ink-2', className)}>
      {children}
    </span>
  )
}
