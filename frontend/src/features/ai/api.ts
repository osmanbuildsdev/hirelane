import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/api/client'

export type AiStatus = { enabled: boolean; provider: string; model: string | null; local: boolean }

export type MatchResult = {
  id: string
  applicationId: string
  resumeId: string
  score: number
  matchedKeywords: string[]
  missingKeywords: string[]
  suggestions: string[]
  model: string
  cached: boolean
  createdAt: string
}

export const useAiStatus = () =>
  useQuery({ queryKey: ['ai', 'status'], queryFn: () => api<AiStatus>('/ai/status'), staleTime: 10 * 60_000 })

const latestKey = (id: string) => ['ai', 'match', id] as const

export const useLatestMatch = (applicationId: string, enabled: boolean) =>
  useQuery({
    queryKey: latestKey(applicationId),
    // 204 (never matched) comes back as undefined; store it as null for TanStack Query.
    queryFn: async () => (await api<MatchResult | undefined>(`/applications/${applicationId}/match/latest`)) ?? null,
    enabled,
  })

export function useRunMatch(applicationId: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (v: { resumeId?: string; force?: boolean }) =>
      api<MatchResult>(`/applications/${applicationId}/match`, { method: 'POST', body: v }),
    onSuccess: (result) => qc.setQueryData(latestKey(applicationId), result),
  })
}
