import { FileText, MoreHorizontal, Upload } from 'lucide-react'
import { useRef, useState, type DragEvent, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useFormError } from '@/features/auth/useFormError'
import { cn } from '@/lib/cn'
import { formatDate } from '@/lib/format'
import { MAX_RESUME_BYTES, openResumeFile, type Resume } from './api'
import { useDeleteResume, useResumes, useUpdateResume, useUploadResume } from './queries'

function formatSize(bytes: number | null) {
  if (bytes == null) return ''
  return bytes < 1024 * 1024 ? `${Math.round(bytes / 1024)} KB` : `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

function PaperPreview() {
  // Abstract page shape, not a rendering of the real PDF.
  return (
    <div aria-hidden="true" className="flex h-[168px] justify-center border-b border-line bg-sidebar pt-[18px]">
      <div className="flex h-[150px] w-[132px] flex-col gap-1.5 rounded-t-[3px] border border-b-0 border-[#E2E0DA] bg-white px-3 py-3.5">
        <div className="h-[7px] w-3/5 rounded-sm bg-[#C9C5BC]" />
        <div className="h-1 w-4/5 rounded-sm bg-line" />
        <div className="mb-1.5 h-1 w-[45%] rounded-sm bg-line" />
        {[100, 100, 70, 100, 85].map((w, i) => (
          <div key={i} className="h-1 rounded-sm bg-line" style={{ width: `${w}%` }} />
        ))}
      </div>
    </div>
  )
}

function ResumeCard({ resume }: { resume: Resume }) {
  const { t, i18n } = useTranslation()
  const update = useUpdateResume()
  const remove = useDeleteResume()
  const [menuOpen, setMenuOpen] = useState(false)
  const [renaming, setRenaming] = useState(false)
  const [label, setLabel] = useState(resume.label)

  const saveLabel = (e: FormEvent) => {
    e.preventDefault()
    if (!label.trim()) return
    update.mutate({ id: resume.id, label: label.trim() }, { onSuccess: () => setRenaming(false) })
  }

  const menuItem = 'block w-full cursor-pointer px-3 py-2 text-left text-[13px] hover:bg-sidebar'

  return (
    <article className={cn('flex flex-col overflow-hidden rounded-panel border border-line bg-white', resume.isDefault && 'border-[#A9CBBE] shadow-[0_0_0_1px_#A9CBBE]')}>
      <PaperPreview />
      <div className="flex flex-col gap-2.5 px-4 py-3.5">
        {renaming ? (
          <form onSubmit={saveLabel} className="flex flex-col gap-2">
            <label htmlFor={`label-${resume.id}`} className="sr-only">
              {t('resumes.label')}
            </label>
            <Input id={`label-${resume.id}`} value={label} maxLength={120} autoFocus onChange={(e) => setLabel(e.target.value)} />
            <div className="flex gap-2">
              <Button type="submit" variant="primary" size="sm" disabled={update.isPending}>
                {t('resumes.save')}
              </Button>
              <Button size="sm" onClick={() => (setRenaming(false), setLabel(resume.label))}>
                {t('resumes.cancel')}
              </Button>
            </div>
          </form>
        ) : (
          <div className="flex items-start gap-2">
            <div className="flex min-w-0 flex-1 flex-col gap-0.5">
              <button type="button" onClick={() => void openResumeFile(resume.id)} className="cursor-pointer truncate text-left font-semibold hover:underline">
                {resume.label}
              </button>
              <span className="truncate text-xs text-muted">
                {[resume.originalFilename, formatSize(resume.sizeBytes), formatDate(resume.createdAt, i18n.language)].filter(Boolean).join(' · ')}
              </span>
            </div>
            <div className="relative">
              <button
                type="button"
                aria-label={t('resumes.more', { label: resume.label })}
                aria-expanded={menuOpen}
                onClick={() => setMenuOpen((v) => !v)}
                className="flex size-8 cursor-pointer items-center justify-center rounded-control text-ink-2 hover:bg-sidebar"
              >
                <MoreHorizontal size={16} aria-hidden="true" />
              </button>
              {menuOpen && (
                <div
                  role="menu"
                  className="absolute top-9 right-0 z-10 w-44 overflow-hidden rounded-card border border-line bg-white py-1 shadow-[0_8px_24px_rgba(28,27,25,.12)]"
                  onMouseLeave={() => setMenuOpen(false)}
                >
                  <button role="menuitem" type="button" className={menuItem} onClick={() => (setMenuOpen(false), void openResumeFile(resume.id))}>
                    {t('resumes.open')}
                  </button>
                  <button role="menuitem" type="button" className={menuItem} onClick={() => (setMenuOpen(false), setRenaming(true))}>
                    {t('resumes.rename')}
                  </button>
                  <button
                    role="menuitem"
                    type="button"
                    className={cn(menuItem, 'text-danger')}
                    onClick={() => {
                      setMenuOpen(false)
                      if (window.confirm(t('resumes.deleteConfirm', { label: resume.label }))) remove.mutate(resume.id)
                    }}
                  >
                    {t('resumes.delete')}
                  </button>
                </div>
              )}
            </div>
          </div>
        )}
        <div className="flex min-h-[26px] items-center gap-1.5">
          {resume.isDefault ? (
            <span className="inline-flex h-5 items-center rounded-badge bg-accent-tint px-[7px] text-xs font-medium text-accent-ink">{t('resumes.default')}</span>
          ) : (
            <Button size="sm" className="h-[26px] px-2 text-xs" disabled={update.isPending} onClick={() => update.mutate({ id: resume.id, isDefault: true })}>
              {t('resumes.makeDefault')}
            </Button>
          )}
        </div>
        {!resume.hasText && <p className="rounded-control bg-warn-tint px-2.5 py-1.5 text-xs text-warn-ink">{t('resumes.noText')}</p>}
        <dl className="grid grid-cols-2 gap-2 border-t border-subtle pt-2.5">
          <div>
            <dt className="text-[11px] text-muted">{t('resumes.usedIn')}</dt>
            <dd className="tabular m-0 text-sm font-medium">{resume.usedIn}</dd>
          </div>
          <div>
            <dt className="text-[11px] text-muted">{t('resumes.replies')}</dt>
            <dd className="tabular m-0 text-sm font-medium">{resume.usedIn ? `${resume.repliedTo} / ${resume.usedIn}` : '—'}</dd>
          </div>
        </dl>
      </div>
    </article>
  )
}

export function ResumesPage() {
  const { t } = useTranslation()
  const resumes = useResumes()
  const upload = useUploadResume()
  const toMessage = useFormError()
  const inputRef = useRef<HTMLInputElement>(null)
  const [dragging, setDragging] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const send = (file: File | undefined) => {
    setError(null)
    if (!file) return
    if (file.size > MAX_RESUME_BYTES) return setError(t('resumes.tooLarge'))
    if (file.type && file.type !== 'application/pdf') return setError(t('resumes.notPdf'))
    upload.mutate({ file }, { onError: (e) => setError(toMessage(e)) })
  }

  const onDrop = (e: DragEvent) => {
    e.preventDefault()
    setDragging(false)
    send(e.dataTransfer.files[0])
  }

  return (
    <>
      <PageHeader title={t('resumes.title')}>
        <Button variant="primary" onClick={() => inputRef.current?.click()} disabled={upload.isPending}>
          <Upload size={14} strokeWidth={1.8} aria-hidden="true" />
          {t('resumes.upload')}
        </Button>
      </PageHeader>
      <div className="flex w-full max-w-[1180px] flex-col gap-5 p-6">
        <p className="m-0 max-w-[640px] text-[13px] text-muted">{t('resumes.intro')}</p>
        <label
          onDragOver={(e) => (e.preventDefault(), setDragging(true))}
          onDragLeave={() => setDragging(false)}
          onDrop={onDrop}
          className={cn(
            'flex cursor-pointer flex-wrap items-center gap-4 rounded-panel border-[1.5px] border-dashed border-[#D3CFC7] bg-canvas px-[22px] py-5',
            dragging && 'border-accent bg-accent-tint',
          )}
        >
          <span className="flex size-10 shrink-0 items-center justify-center rounded-card border border-line bg-white text-ink-2">
            <FileText size={18} strokeWidth={1.5} aria-hidden="true" />
          </span>
          <span className="min-w-[220px] flex-1">
            <span className="block font-medium">{upload.isPending ? t('resumes.uploading') : t('resumes.dropTitle')}</span>
            <span className="block text-[13px] text-muted">{t('resumes.dropHint')}</span>
          </span>
          <input
            ref={inputRef}
            type="file"
            accept="application/pdf,.pdf"
            className="sr-only"
            onChange={(e) => {
              send(e.target.files?.[0])
              e.target.value = ''
            }}
          />
        </label>
        {error && (
          <p role="alert" className="rounded-control bg-warn-tint px-3 py-2 text-[13px] text-warn-ink">
            {error}
          </p>
        )}
        {resumes.data?.length === 0 && <p className="text-muted">{t('resumes.empty')}</p>}
        {resumes.isError && (
          <p role="alert" className="text-danger">
            {t('errors.generic')}
          </p>
        )}
        <div className="grid grid-cols-[repeat(auto-fill,minmax(280px,1fr))] gap-4">
          {resumes.data?.map((r) => <ResumeCard key={r.id} resume={r} />)}
        </div>
      </div>
    </>
  )
}
