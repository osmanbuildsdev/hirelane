import type { InputHTMLAttributes, Ref } from 'react'
import { cn } from '@/lib/cn'

export function Input({
  className,
  ref,
  ...props
}: InputHTMLAttributes<HTMLInputElement> & { ref?: Ref<HTMLInputElement> }) {
  return (
    <input
      ref={ref}
      className={cn(
        'h-[38px] w-full rounded-control border border-line-strong bg-white px-3 text-ink placeholder:text-muted',
        'focus-visible:border-accent focus-visible:outline-2 focus-visible:-outline-offset-1 focus-visible:outline-accent',
        'aria-[invalid=true]:border-danger',
        className,
      )}
      {...props}
    />
  )
}
