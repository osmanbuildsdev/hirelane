import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/api/client'

export type Experience = { company: string | null; title: string | null; start: string | null; end: string | null; description: string | null }
export type Education = { school: string | null; degree: string | null; field: string | null; start: string | null; end: string | null }

/** What the browser extension fills application forms with. Every field is optional. */
export type Profile = {
  firstName: string | null
  lastName: string | null
  email: string | null
  phone: string | null
  address: string | null
  city: string | null
  country: string | null
  postalCode: string | null
  birthDate: string | null
  linkedinUrl: string | null
  githubUrl: string | null
  portfolioUrl: string | null
  currentTitle: string | null
  currentCompany: string | null
  yearsOfExperience: number | null
  salaryExpectation: string | null
  noticePeriod: string | null
  willingToRelocate: boolean | null
  workAuthorization: string | null
  militaryStatus: string | null
  summary: string | null
  experience: Experience[]
  education: Education[]
  /** 'en' or 'tr' forces the language of AI answers; null follows each question. */
  answerLanguage: 'en' | 'tr' | null
}

export type BankAnswer = { id: string; question: string; answer: string; createdAt: string; updatedAt: string }

const PROFILE = ['profile'] as const
const ANSWERS = ['answers'] as const

export const useProfile = () => useQuery({ queryKey: PROFILE, queryFn: () => api<Profile>('/profile') })

export function useSaveProfile() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (p: Profile) => api<Profile>('/profile', { method: 'PUT', body: p }),
    onSuccess: (saved) => qc.setQueryData(PROFILE, saved),
  })
}

/** A draft read from the résumé by the AI. Not saved until the user saves the form. */
export const useImportProfile = () =>
  useMutation({ mutationFn: (resumeId?: string) => api<Profile>('/profile/import', { method: 'POST', body: { resumeId } }) })

export const useAnswers = () => useQuery({ queryKey: ANSWERS, queryFn: () => api<BankAnswer[]>('/answers') })

export function useSaveAnswer() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (v: { id?: string; question: string; answer: string }) =>
      v.id
        ? api<BankAnswer>(`/answers/${v.id}`, { method: 'PUT', body: { question: v.question, answer: v.answer } })
        : api<BankAnswer>('/answers', { method: 'POST', body: { question: v.question, answer: v.answer } }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ANSWERS }),
  })
}

export function useDeleteAnswer() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<void>(`/answers/${id}`, { method: 'DELETE' }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ANSWERS }),
  })
}

/** Fills only what the user has left empty, so a résumé import never overwrites their edits. */
export function mergeDraft(current: Profile, draft: Profile): { merged: Profile; count: number } {
  let count = 0
  const merged = { ...current }
  for (const key of Object.keys(draft) as (keyof Profile)[]) {
    const value = draft[key]
    const empty = (v: unknown) => v == null || v === '' || (Array.isArray(v) && v.length === 0)
    if (!empty(value) && empty(current[key])) {
      ;(merged as Record<string, unknown>)[key] = value
      count++
    }
  }
  return { merged, count }
}
