import { X } from 'lucide-react'
import { useEffect, useRef, type ReactNode } from 'react'
import { cn } from '@/lib/cn'

type DialogProps = {
  open: boolean
  onClose: () => void
  title: string
  children: ReactNode
  /** "center" is a modal dialog; "right" slides in as a side drawer. */
  placement?: 'center' | 'right'
  closeLabel?: string
  className?: string
  header?: ReactNode
}

/**
 * Native <dialog>: the browser handles focus trapping, Esc, and making the page behind inert.
 */
export function Dialog({ open, onClose, title, children, placement = 'center', closeLabel = 'Close', className, header }: DialogProps) {
  const ref = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const el = ref.current
    if (!el) return
    if (open && !el.open) {
      if (typeof el.showModal === 'function') el.showModal()
      else el.setAttribute('open', '')
    }
    if (!open && el.open) el.close()
  }, [open])

  return (
    <dialog
      ref={ref}
      aria-label={title}
      onClose={onClose}
      onCancel={(e) => {
        e.preventDefault()
        onClose()
      }}
      onClick={(e) => {
        if (e.target === ref.current) onClose()
      }}
      className={cn(
        'm-0 bg-white p-0 text-ink backdrop:bg-ink/25',
        placement === 'center' &&
          'top-[8vh] left-1/2 max-h-[84vh] w-[min(560px,calc(100vw-32px))] -translate-x-1/2 rounded-dialog border border-line shadow-[0_16px_48px_rgba(28,27,25,.16)]',
        placement === 'right' &&
          'top-0 right-0 left-auto h-dvh max-h-dvh w-[min(640px,100vw)] max-w-none border-l border-line-strong shadow-[-12px_0_40px_rgba(28,27,25,.12)]',
        className,
      )}
    >
      {open && (
        <div className="flex h-full max-h-[inherit] flex-col">
          {header ?? (
            <div className="flex items-center gap-3 border-b border-line px-6 py-4">
              <h2 className="flex-1 text-base font-semibold">{title}</h2>
              <button
                type="button"
                aria-label={closeLabel}
                onClick={onClose}
                className="flex size-8 cursor-pointer items-center justify-center rounded-control text-ink-2 hover:bg-sidebar"
              >
                <X size={16} strokeWidth={1.5} aria-hidden="true" />
              </button>
            </div>
          )}
          <div className="min-h-0 flex-1 overflow-y-auto">{children}</div>
        </div>
      )}
    </dialog>
  )
}
