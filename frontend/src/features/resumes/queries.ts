import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { keys as appKeys } from '@/features/applications/queries'
import { deleteResume, fetchResumes, updateResume, uploadResume } from './api'

const KEY = ['resumes'] as const

export const useResumes = () => useQuery({ queryKey: KEY, queryFn: fetchResumes })

export function useUploadResume() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (v: { file: File; label?: string }) => uploadResume(v.file, v.label),
    onSuccess: () => qc.invalidateQueries({ queryKey: KEY }),
  })
}

export function useUpdateResume() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (v: { id: string; label?: string; isDefault?: true }) => updateResume(v.id, { label: v.label, isDefault: v.isDefault }),
    onSuccess: () => qc.invalidateQueries({ queryKey: KEY }),
  })
}

export function useDeleteResume() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: deleteResume,
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: KEY })
      // applications that used it are now detached
      void qc.invalidateQueries({ queryKey: appKeys.all })
    },
  })
}
