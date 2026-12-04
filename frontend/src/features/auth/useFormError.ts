import { useTranslation } from 'react-i18next'
import { ApiError } from '@/api/client'

/** Turns an API or network failure into a message a person can act on. */
export function useFormError() {
  const { t } = useTranslation()
  return (err: unknown): string => {
    if (err instanceof ApiError) return err.problem.detail ?? t('errors.generic')
    if (err instanceof TypeError) return t('errors.network')
    return t('errors.generic')
  }
}
