import { useTranslation } from 'react-i18next'
import { Dialog } from '@/components/ui/dialog'
import { useResumes } from '@/features/resumes/queries'
import { ApplicationForm } from './ApplicationForm'
import { useCreateApplication } from './queries'
import type { ApplicationStatus } from './types'

export function NewApplicationDialog({
  open,
  onClose,
  initialStatus,
}: {
  open: boolean
  onClose: () => void
  initialStatus?: ApplicationStatus
}) {
  const { t } = useTranslation()
  const create = useCreateApplication()
  const resumes = useResumes()
  const ready = resumes.isSuccess || resumes.isError
  return (
    <Dialog open={open} onClose={onClose} title={t('form.newTitle')} closeLabel={t('drawer.close')}>
      {ready && (
      <ApplicationForm
        key={initialStatus ?? 'new'}
        resumes={resumes.data ?? []}
        initialStatus={initialStatus}
        submitLabel={t('form.create')}
        onCancel={onClose}
        onSubmit={async (input) => {
          await create.mutateAsync(input)
          onClose()
        }}
      />
      )}
    </Dialog>
  )
}
