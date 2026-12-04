import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import * as apiFns from './api'
import type { ListParams } from './api'
import { applyMove } from './board-utils'
import type { Application, ApplicationInput, ApplicationStatus } from './types'

export const keys = {
  all: ['applications'] as const,
  board: () => [...keys.all, 'board'] as const,
  list: (p: ListParams) => [...keys.all, 'list', p] as const,
  detail: (id: string) => [...keys.all, 'detail', id] as const,
  events: (id: string) => [...keys.all, 'events', id] as const,
}

export const useBoard = () => useQuery({ queryKey: keys.board(), queryFn: apiFns.fetchBoard })

export const useApplications = (params: ListParams) =>
  useQuery({ queryKey: keys.list(params), queryFn: () => apiFns.fetchApplications(params), placeholderData: keepPreviousData })

export const useApplication = (id: string | null) =>
  useQuery({ queryKey: keys.detail(id ?? ''), queryFn: () => apiFns.fetchApplication(id!), enabled: !!id })

export const useEvents = (id: string | null) =>
  useQuery({ queryKey: keys.events(id ?? ''), queryFn: () => apiFns.fetchEvents(id!), enabled: !!id })

/** Board drag and drop: update the cache first, roll back if the server refuses. */
export function useMoveApplication() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (v: { id: string; status: ApplicationStatus; position: number }) =>
      apiFns.moveApplication(v.id, v.status, v.position),
    onMutate: async (v) => {
      await qc.cancelQueries({ queryKey: keys.board() })
      const previous = qc.getQueryData<Application[]>(keys.board())
      if (previous) qc.setQueryData(keys.board(), applyMove(previous, v.id, v.status, v.position))
      return { previous }
    },
    onError: (_err, _v, ctx) => {
      if (ctx?.previous) qc.setQueryData(keys.board(), ctx.previous)
    },
    onSettled: (_data, _err, v) => {
      void qc.invalidateQueries({ queryKey: keys.all })
      void qc.invalidateQueries({ queryKey: keys.events(v.id) })
    },
  })
}

export function useCreateApplication() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (input: ApplicationInput) => apiFns.createApplication(input),
    onSuccess: () => qc.invalidateQueries({ queryKey: keys.all }),
  })
}

export function useUpdateApplication(id: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (patch: Partial<ApplicationInput>) => apiFns.updateApplication(id, patch),
    onSuccess: (updated) => {
      qc.setQueryData(keys.detail(id), updated)
      void qc.invalidateQueries({ queryKey: keys.all })
    },
  })
}

export function useDeleteApplication() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => apiFns.deleteApplication(id),
    onSuccess: (_d, id) => {
      qc.removeQueries({ queryKey: keys.detail(id) })
      void qc.invalidateQueries({ queryKey: keys.all })
    },
  })
}

export function useAddNote(id: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (text: string) => apiFns.addNote(id, text),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: keys.events(id) })
      void qc.invalidateQueries({ queryKey: keys.all })
    },
  })
}
