import { cn } from '@/lib/cn'

export type ApplicationStatus = 'SAVED' | 'APPLIED' | 'INTERVIEW' | 'OFFER' | 'REJECTED' | 'WITHDRAWN'

const colors: Record<ApplicationStatus, string> = {
  SAVED: 'bg-status-saved',
  APPLIED: 'bg-status-applied',
  INTERVIEW: 'bg-status-interview',
  OFFER: 'bg-status-offer',
  REJECTED: 'bg-status-rejected',
  WITHDRAWN: 'bg-status-withdrawn',
}

/** Decorative: always render the status label next to it. */
export function StatusDot({ status, className }: { status: ApplicationStatus; className?: string }) {
  return <span aria-hidden="true" className={cn('inline-block size-[7px] shrink-0 rounded-full', colors[status], className)} />
}
