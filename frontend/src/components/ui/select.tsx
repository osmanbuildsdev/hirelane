import type { Ref, SelectHTMLAttributes } from 'react'
import { cn } from '@/lib/cn'

export function Select({ className, ref, ...props }: SelectHTMLAttributes<HTMLSelectElement> & { ref?: Ref<HTMLSelectElement> }) {
  return (
    <select
      ref={ref}
      className={cn(
        'h-[38px] w-full cursor-pointer rounded-control border border-line-strong bg-white px-2.5 text-ink',
        'focus-visible:border-accent focus-visible:outline-2 focus-visible:-outline-offset-1 focus-visible:outline-accent',
        className,
      )}
      {...props}
    />
  )
}
