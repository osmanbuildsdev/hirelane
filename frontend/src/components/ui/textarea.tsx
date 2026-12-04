import type { Ref, TextareaHTMLAttributes } from 'react'
import { cn } from '@/lib/cn'

export function Textarea({ className, ref, ...props }: TextareaHTMLAttributes<HTMLTextAreaElement> & { ref?: Ref<HTMLTextAreaElement> }) {
  return (
    <textarea
      ref={ref}
      className={cn(
        'min-h-[76px] w-full resize-y rounded-card border border-line-strong bg-white px-3 py-2.5 text-[13px] text-ink placeholder:text-muted',
        'focus-visible:border-accent focus-visible:outline-2 focus-visible:-outline-offset-1 focus-visible:outline-accent',
        className,
      )}
      {...props}
    />
  )
}
