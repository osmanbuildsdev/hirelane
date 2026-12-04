import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/api/client'

export type Reminder = {
  id: string
  applicationId: string
  companyName: string
  title: string
  dueAt: string
  daysWaiting: number
}

const KEY = ['reminders'] as const

export const useReminders = () =>
  useQuery({ queryKey: KEY, queryFn: () => api<Reminder[]>('/reminders'), refetchInterval: 5 * 60_000 })

export function useResolveReminder() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (v: { id: string; status: 'DONE' | 'DISMISSED' }) =>
      api<void>(`/reminders/${v.id}`, { method: 'PATCH', body: { status: v.status } }),
    onMutate: async (v) => {
      await qc.cancelQueries({ queryKey: KEY })
      const previous = qc.getQueryData<Reminder[]>(KEY)
      qc.setQueryData<Reminder[]>(KEY, (list) => list?.filter((r) => r.id !== v.id))
      return { previous }
    },
    onError: (_e, _v, ctx) => ctx?.previous && qc.setQueryData(KEY, ctx.previous),
    onSettled: () => qc.invalidateQueries({ queryKey: KEY }),
  })
}

export function useSnoozeReminder() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (v: { id: string; days: number }) =>
      api<void>(`/reminders/${v.id}/snooze`, { method: 'POST', body: { days: v.days } }),
    onSuccess: () => qc.invalidateQueries({ queryKey: KEY }),
  })
}
