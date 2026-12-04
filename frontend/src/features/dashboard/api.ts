import { useQuery } from '@tanstack/react-query'
import { api } from '@/api/client'
import type { ApplicationStatus } from '@/features/applications/types'

export type Overview = {
  days: number | null
  sent: number
  sentPreviousPeriod: number | null
  responded: number
  responseRate: number | null
  interviews: number
  offers: number
  medianDaysToReply: number | null
  byStatus: Record<ApplicationStatus, number>
}
export type SourceStat = { source: string; sent: number; responded: number; responseRate: number | null }
export type Activity = { weeks: number; series: { weekStart: string; sent: number }[] }

const q = (days: number | null) => (days ? `?days=${days}` : '')

export const useOverview = (days: number | null) =>
  useQuery({ queryKey: ['stats', 'overview', days], queryFn: () => api<Overview>(`/stats/overview${q(days)}`) })

export const useSources = (days: number | null) =>
  useQuery({ queryKey: ['stats', 'sources', days], queryFn: () => api<SourceStat[]>(`/stats/sources${q(days)}`) })

export const useActivity = (weeks = 12) =>
  useQuery({ queryKey: ['stats', 'activity', weeks], queryFn: () => api<Activity>(`/stats/activity?weeks=${weeks}`) })
