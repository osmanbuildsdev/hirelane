import type { ApplicationStatus } from '@/components/ui/status-dot'

export type { ApplicationStatus }

export const STATUSES: ApplicationStatus[] = ['SAVED', 'APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED', 'WITHDRAWN']
export const ACTIVE_STATUSES: ApplicationStatus[] = ['SAVED', 'APPLIED', 'INTERVIEW', 'OFFER']
export const CLOSED_STATUSES: ApplicationStatus[] = ['REJECTED', 'WITHDRAWN']

export const SOURCES = [
  'LINKEDIN',
  'KARIYER_NET',
  'TECHCAREER',
  'YOUTHALL',
  'INDEED',
  'COMPANY_SITE',
  'REFERRAL',
  'OTHER',
] as const
export type Source = (typeof SOURCES)[number]

export const WORK_MODES = ['REMOTE', 'HYBRID', 'ONSITE'] as const
export type WorkMode = (typeof WORK_MODES)[number]

export type Application = {
  id: string
  company: { id: string; name: string; website: string | null }
  title: string
  jobUrl: string | null
  source: Source | null
  status: ApplicationStatus
  boardPosition: number
  workMode: WorkMode | null
  location: string | null
  salaryMin: number | null
  salaryMax: number | null
  currency: string | null
  description: string | null
  notes: string | null
  resumeId: string | null
  appliedAt: string | null
  lastActivityAt: string
  createdAt: string
  updatedAt: string
}

export type ApplicationInput = {
  companyName: string
  title: string
  jobUrl?: string
  source?: Source | null
  status?: ApplicationStatus
  workMode?: WorkMode | null
  location?: string
  salaryMin?: number | null
  salaryMax?: number | null
  currency?: string
  description?: string
  notes?: string
  resumeId?: string
  clearResume?: boolean
}

export type EventType = 'CREATED' | 'STATUS_CHANGED' | 'NOTE_ADDED' | 'INTERVIEW_SCHEDULED' | 'REMINDER_SENT'

export type ApplicationEvent = {
  id: string
  type: EventType
  fromStatus: ApplicationStatus | null
  toStatus: ApplicationStatus | null
  text: string | null
  createdAt: string
}

export type Page<T> = {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}
