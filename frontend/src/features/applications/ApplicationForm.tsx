import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Field } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { useFormError } from '@/features/auth/useFormError'
import type { Resume } from '@/features/resumes/api'
import { SOURCES, STATUSES, WORK_MODES, type Application, type ApplicationInput, type ApplicationStatus } from './types'

const optionalInt = z
  .union([z.literal(''), z.coerce.number().int().min(0)])
  .transform((v) => (v === '' ? null : v))

const schema = z
  .object({
    companyName: z.string().trim().min(1, 'validation.required').max(200),
    title: z.string().trim().min(1, 'validation.required').max(200),
    jobUrl: z.union([z.literal(''), z.url({ protocol: /^https?$/, error: 'form.urlInvalid' })]),
    source: z.string(),
    status: z.enum(STATUSES),
    workMode: z.string(),
    location: z.string().max(200),
    salaryMin: optionalInt,
    salaryMax: optionalInt,
    currency: z.union([z.literal(''), z.string().regex(/^[A-Za-z]{3}$/, 'form.currencyInvalid')]),
    description: z.string().max(50_000),
    resumeId: z.string(),
  })
  .refine((v) => v.salaryMin == null || v.salaryMax == null || v.salaryMin <= v.salaryMax, {
    path: ['salaryMax'],
    message: 'form.salaryOrder',
  })

type FormIn = z.input<typeof schema>
type FormOut = z.output<typeof schema>

function toDefaults(app: Application | undefined, initialStatus: ApplicationStatus | undefined, resumes: Resume[]): FormIn {
  return {
    companyName: app?.company.name ?? '',
    title: app?.title ?? '',
    jobUrl: app?.jobUrl ?? '',
    source: app?.source ?? '',
    status: app?.status ?? initialStatus ?? 'SAVED',
    workMode: app?.workMode ?? '',
    location: app?.location ?? '',
    salaryMin: app?.salaryMin ?? '',
    salaryMax: app?.salaryMax ?? '',
    currency: app?.currency ?? '',
    description: app?.description ?? '',
    resumeId: app ? (app.resumeId ?? '') : (resumes.find((r) => r.isDefault)?.id ?? ''),
  }
}

function toInput(v: FormOut, editing: boolean): ApplicationInput {
  return {
    ...(v.resumeId ? { resumeId: v.resumeId } : editing ? { clearResume: true } : {}),
    companyName: v.companyName,
    title: v.title,
    jobUrl: v.jobUrl,
    source: (v.source || null) as ApplicationInput['source'],
    status: v.status,
    workMode: (v.workMode || null) as ApplicationInput['workMode'],
    location: v.location,
    salaryMin: v.salaryMin,
    salaryMax: v.salaryMax,
    currency: v.currency.toUpperCase(),
    description: v.description,
  }
}

type Props = {
  application?: Application
  initialStatus?: ApplicationStatus
  /** Loaded by the caller so the default résumé can be preselected. */
  resumes: Resume[]
  /** Status is set by moving the card once the application exists. */
  showStatus?: boolean
  submitLabel: string
  onSubmit: (input: ApplicationInput) => Promise<unknown>
  onCancel: () => void
}

export function ApplicationForm({ application, initialStatus, resumes, showStatus = true, submitLabel, onSubmit, onCancel }: Props) {
  const { t } = useTranslation()
  const toMessage = useFormError()
  const [formError, setFormError] = useState<string | null>(null)
  const { register, handleSubmit, formState } = useForm<FormIn, unknown, FormOut>({
    resolver: zodResolver(schema),
    defaultValues: toDefaults(application, initialStatus, resumes),
  })
  const { errors, isSubmitting } = formState
  const err = (key: keyof FormIn) => (errors[key]?.message ? t(errors[key].message) : undefined)
  const aria = (key: keyof FormIn) => ({
    'aria-invalid': !!errors[key],
    'aria-describedby': errors[key] ? `${key}-error` : undefined,
  })

  const submit = handleSubmit(async (values) => {
    setFormError(null)
    try {
      await onSubmit(toInput(values, !!application))
    } catch (e) {
      setFormError(toMessage(e))
    }
  })

  return (
    <form onSubmit={submit} noValidate className="flex flex-col gap-4 p-6">
      {formError && (
        <p role="alert" className="rounded-control bg-warn-tint px-3 py-2 text-[13px] text-warn-ink">
          {formError}
        </p>
      )}
      <div className="grid gap-4 sm:grid-cols-2">
        <Field id="companyName" label={t('form.company')} error={err('companyName')}>
          <Input id="companyName" autoComplete="organization" autoFocus {...aria('companyName')} {...register('companyName')} />
        </Field>
        <Field id="title" label={t('form.title')} error={err('title')}>
          <Input id="title" {...aria('title')} {...register('title')} />
        </Field>
      </div>
      <Field id="jobUrl" label={t('form.jobUrl')} error={err('jobUrl')}>
        <Input id="jobUrl" type="url" inputMode="url" placeholder="https://" {...aria('jobUrl')} {...register('jobUrl')} />
      </Field>
      <div className={showStatus ? 'grid gap-4 sm:grid-cols-3' : 'grid gap-4 sm:grid-cols-2'}>
        {showStatus && (
          <Field id="status" label={t('form.status')}>
            <Select id="status" {...register('status')}>
              {STATUSES.map((s) => (
                <option key={s} value={s}>
                  {t(`status.${s}`)}
                </option>
              ))}
            </Select>
          </Field>
        )}
        <Field id="source" label={t('form.source')}>
          <Select id="source" {...register('source')}>
            <option value="">{t('form.none')}</option>
            {SOURCES.map((s) => (
              <option key={s} value={s}>
                {t(`source.${s}`)}
              </option>
            ))}
          </Select>
        </Field>
        <Field id="workMode" label={t('form.workMode')}>
          <Select id="workMode" {...register('workMode')}>
            <option value="">{t('form.none')}</option>
            {WORK_MODES.map((m) => (
              <option key={m} value={m}>
                {t(`workMode.${m}`)}
              </option>
            ))}
          </Select>
        </Field>
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field id="location" label={t('form.location')}>
          <Input id="location" {...register('location')} />
        </Field>
        <Field id="resumeId" label={t('form.resume')}>
          <Select id="resumeId" {...register('resumeId')}>
            {(application || resumes.length === 0) && <option value="">{t('form.noResume')}</option>}
            {resumes.map((r) => (
              <option key={r.id} value={r.id}>
                {r.isDefault ? `${r.label} (${t('resumes.default')})` : r.label}
              </option>
            ))}
          </Select>
        </Field>
      </div>
      <fieldset className="grid gap-4 sm:grid-cols-[1fr_1fr_110px]">
        <legend className="sr-only">{t('form.salary')}</legend>
        <Field id="salaryMin" label={t('form.salaryMin')} error={err('salaryMin')}>
          <Input id="salaryMin" type="number" min={0} inputMode="numeric" className="tabular" {...aria('salaryMin')} {...register('salaryMin')} />
        </Field>
        <Field id="salaryMax" label={t('form.salaryMax')} error={err('salaryMax')}>
          <Input id="salaryMax" type="number" min={0} inputMode="numeric" className="tabular" {...aria('salaryMax')} {...register('salaryMax')} />
        </Field>
        <Field id="currency" label={t('form.currency')} error={err('currency')}>
          <Input id="currency" maxLength={3} placeholder="TRY" className="uppercase" {...aria('currency')} {...register('currency')} />
        </Field>
      </fieldset>
      <Field id="description" label={t('form.description')}>
        <Textarea id="description" rows={4} aria-describedby="description-hint" {...register('description')} />
        <p id="description-hint" className="text-xs text-muted">
          {t('form.descriptionHint')}
        </p>
      </Field>
      <div className="flex justify-end gap-2 border-t border-line pt-4">
        <Button onClick={onCancel}>{t('form.cancel')}</Button>
        <Button type="submit" variant="primary" disabled={isSubmitting}>
          {submitLabel}
        </Button>
      </div>
    </form>
  )
}
