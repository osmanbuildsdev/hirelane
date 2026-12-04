import { api } from '@/api/client'
import type { Application, ApplicationEvent, ApplicationInput, ApplicationStatus, Page, Source } from './types'

export type ListParams = {
  status?: ApplicationStatus[]
  source?: Source
  q?: string
  page?: number
  size?: number
  sort?: string
}

function toQuery(params: ListParams) {
  const search = new URLSearchParams()
  params.status?.forEach((s) => search.append('status', s))
  if (params.source) search.set('source', params.source)
  if (params.q?.trim()) search.set('q', params.q.trim())
  if (params.page !== undefined) search.set('page', String(params.page))
  if (params.size !== undefined) search.set('size', String(params.size))
  if (params.sort) search.set('sort', params.sort)
  const s = search.toString()
  return s ? `?${s}` : ''
}

export const fetchBoard = () => api<Application[]>('/applications/board')
export const fetchApplications = (params: ListParams) => api<Page<Application>>(`/applications${toQuery(params)}`)
export const fetchApplication = (id: string) => api<Application>(`/applications/${id}`)
export const createApplication = (input: ApplicationInput) =>
  api<Application>('/applications', { method: 'POST', body: input })
export const updateApplication = (id: string, patch: Partial<ApplicationInput>) =>
  api<Application>(`/applications/${id}`, { method: 'PATCH', body: patch })
export const moveApplication = (id: string, status: ApplicationStatus, position: number) =>
  api<Application>(`/applications/${id}/move`, { method: 'PATCH', body: { status, position } })
export const deleteApplication = (id: string) => api<void>(`/applications/${id}`, { method: 'DELETE' })
export const fetchEvents = (id: string) => api<ApplicationEvent[]>(`/applications/${id}/events`)
export const addNote = (id: string, text: string) =>
  api<ApplicationEvent>(`/applications/${id}/notes`, { method: 'POST', body: { text } })
export const searchCompanies = (q: string) =>
  api<{ id: string; name: string; website: string | null }[]>(`/companies?q=${encodeURIComponent(q)}`)
