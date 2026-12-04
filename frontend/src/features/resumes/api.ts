import { api, apiBlob } from '@/api/client'

export type Resume = {
  id: string
  label: string
  originalFilename: string | null
  sizeBytes: number | null
  isDefault: boolean
  hasText: boolean
  usedIn: number
  repliedTo: number
  createdAt: string
}

export const MAX_RESUME_BYTES = 5 * 1024 * 1024

export const fetchResumes = () => api<Resume[]>('/resumes')

export function uploadResume(file: File, label?: string) {
  const form = new FormData()
  form.append('file', file)
  const q = label?.trim() ? `?label=${encodeURIComponent(label.trim())}` : ''
  return api<Resume>(`/resumes${q}`, { method: 'POST', form })
}

export const updateResume = (id: string, patch: { label?: string; isDefault?: true }) =>
  api<Resume>(`/resumes/${id}`, { method: 'PATCH', body: patch })

export const deleteResume = (id: string) => api<void>(`/resumes/${id}`, { method: 'DELETE' })

/** Opens the PDF in a new tab through a short-lived object URL. */
export async function openResumeFile(id: string) {
  const tab = window.open('', '_blank')
  const blob = await apiBlob(`/resumes/${id}/file`)
  const url = URL.createObjectURL(blob)
  if (tab) tab.location.href = url
  else window.location.assign(url)
  setTimeout(() => URL.revokeObjectURL(url), 60_000)
}
