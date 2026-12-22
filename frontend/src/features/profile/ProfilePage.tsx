import { Lock, Plus, Sparkles, Trash2 } from 'lucide-react'
import { useState, type FormEvent, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Field } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { useAiStatus } from '@/features/ai/api'
import { useFormError } from '@/features/auth/useFormError'
import { useResumes } from '@/features/resumes/queries'
import {
  mergeDraft,
  useAnswers,
  useDeleteAnswer,
  useImportProfile,
  useProfile,
  useSaveAnswer,
  useSaveProfile,
  type BankAnswer,
  type Education,
  type Experience,
  type Profile,
} from './api'

type TextKey = {
  [K in keyof Profile]: Profile[K] extends string | null ? K : never
}[keyof Profile]

function Section({ title, hint, children }: { title: string; hint?: ReactNode; children: ReactNode }) {
  return (
    <section className="flex flex-col gap-3.5 border-t border-line pt-6 first:border-t-0 first:pt-0">
      <div className="flex flex-col gap-1">
        <h2 className="text-sm font-semibold">{title}</h2>
        {hint && <p className="m-0 text-[13px] text-muted">{hint}</p>}
      </div>
      {children}
    </section>
  )
}

const grid = 'grid grid-cols-1 gap-3.5 sm:grid-cols-2'

function ProfileForm({ initial }: { initial: Profile }) {
  const { t } = useTranslation()
  const formError = useFormError()
  const [p, setP] = useState<Profile>(initial)
  const [notice, setNotice] = useState<string | null>(null)
  const save = useSaveProfile()
  const importDraft = useImportProfile()
  const ai = useAiStatus()
  const resumes = useResumes()

  const text = (key: TextKey, label: string, props: { type?: string; placeholder?: string; maxLength?: number } = {}) => (
    <Field id={`p-${key}`} label={label}>
      <Input
        id={`p-${key}`}
        value={p[key] ?? ''}
        onChange={(e) => setP({ ...p, [key]: e.target.value || null })}
        {...props}
      />
    </Field>
  )

  const onSubmit = (e: FormEvent) => {
    e.preventDefault()
    setNotice(null)
    save.mutate(p, { onSuccess: (saved) => setP(saved) })
  }

  const onImport = () => {
    setNotice(null)
    importDraft.mutate(undefined, {
      onSuccess: (draft) => {
        const { merged, count } = mergeDraft(p, draft)
        setP(merged)
        setNotice(count ? t('profile.imported', { count }) : t('profile.importedNothing'))
      },
    })
  }

  const setExp = (i: number, patch: Partial<Experience>) =>
    setP({ ...p, experience: p.experience.map((e, j) => (j === i ? { ...e, ...patch } : e)) })
  const setEdu = (i: number, patch: Partial<Education>) =>
    setP({ ...p, education: p.education.map((e, j) => (j === i ? { ...e, ...patch } : e)) })

  const canImport = ai.data?.enabled && (resumes.data?.length ?? 0) > 0

  return (
    <form onSubmit={onSubmit} className="flex max-w-3xl flex-col gap-6">
      <div className="flex items-start gap-3 rounded-card border border-line bg-canvas px-4 py-3 text-[13px]">
        <Lock size={15} strokeWidth={1.5} className="mt-0.5 flex-none text-muted" aria-hidden="true" />
        <p className="m-0 text-ink-2">{t('profile.privacy')}</p>
      </div>

      {canImport && (
        <div className="flex flex-wrap items-center gap-3">
          <Button onClick={onImport} disabled={importDraft.isPending}>
            <Sparkles size={15} strokeWidth={1.5} aria-hidden="true" />
            {importDraft.isPending ? t('profile.importing') : t('profile.import')}
          </Button>
          <span className="text-[13px] text-muted">{t('profile.importHint')}</span>
        </div>
      )}
      {(notice || importDraft.isError) && (
        <p role="status" className="m-0 rounded-card bg-accent-tint px-3 py-2 text-[13px] text-accent-ink">
          {importDraft.isError ? formError(importDraft.error) : notice}
        </p>
      )}

      <Section title={t('profile.personal')}>
        <div className={grid}>
          {text('firstName', t('profile.firstName'))}
          {text('lastName', t('profile.lastName'))}
          {text('email', t('profile.email'), { type: 'email' })}
          {text('phone', t('profile.phone'), { type: 'tel' })}
          {text('city', t('profile.city'))}
          {text('country', t('profile.country'))}
          {text('address', t('profile.address'))}
          {text('postalCode', t('profile.postalCode'))}
          {text('birthDate', t('profile.birthDate'), { type: 'date' })}
        </div>
      </Section>

      <Section title={t('profile.links')}>
        <div className={grid}>
          {text('linkedinUrl', 'LinkedIn', { type: 'url', placeholder: 'https://linkedin.com/in/…' })}
          {text('githubUrl', 'GitHub', { type: 'url', placeholder: 'https://github.com/…' })}
          {text('portfolioUrl', t('profile.portfolio'), { type: 'url' })}
        </div>
      </Section>

      <Section title={t('profile.work')} hint={t('profile.workHint')}>
        <div className={grid}>
          {text('currentTitle', t('profile.currentTitle'))}
          {text('currentCompany', t('profile.currentCompany'))}
          <Field id="p-years" label={t('profile.years')}>
            <Input
              id="p-years"
              type="number"
              min={0}
              max={60}
              value={p.yearsOfExperience ?? ''}
              onChange={(e) => setP({ ...p, yearsOfExperience: e.target.value === '' ? null : Number(e.target.value) })}
            />
          </Field>
          {text('salaryExpectation', t('profile.salary'), { placeholder: t('profile.salaryPlaceholder') })}
          {text('noticePeriod', t('profile.notice'), { placeholder: t('profile.noticePlaceholder') })}
          <Field id="p-relocate" label={t('profile.relocate')}>
            <Select
              id="p-relocate"
              value={p.willingToRelocate == null ? '' : String(p.willingToRelocate)}
              onChange={(e) => setP({ ...p, willingToRelocate: e.target.value === '' ? null : e.target.value === 'true' })}
            >
              <option value="">—</option>
              <option value="true">{t('profile.yes')}</option>
              <option value="false">{t('profile.no')}</option>
            </Select>
          </Field>
          {text('workAuthorization', t('profile.workAuth'), { placeholder: t('profile.workAuthPlaceholder') })}
          {text('militaryStatus', t('profile.military'), { placeholder: t('profile.militaryPlaceholder') })}
        </div>
        <Field id="p-language" label={t('profile.answerLanguage')} hint={<span className="text-xs text-muted">{t('profile.answerLanguageHint')}</span>}>
          <Select
            id="p-language"
            className="sm:max-w-xs"
            value={p.answerLanguage ?? ''}
            onChange={(e) => setP({ ...p, answerLanguage: e.target.value === '' ? null : (e.target.value as 'en' | 'tr') })}
          >
            <option value="">{t('profile.languageAuto')}</option>
            <option value="en">English</option>
            <option value="tr">Türkçe</option>
          </Select>
        </Field>
        <Field id="p-summary" label={t('profile.summary')}>
          <Textarea
            id="p-summary"
            rows={4}
            maxLength={3000}
            value={p.summary ?? ''}
            onChange={(e) => setP({ ...p, summary: e.target.value || null })}
          />
        </Field>
      </Section>

      <Section title={t('profile.experience')}>
        {p.experience.map((e, i) => (
          <fieldset key={i} className="flex flex-col gap-3 rounded-card border border-line p-3.5">
            <legend className="sr-only">{t('profile.experience')} {i + 1}</legend>
            <div className={grid}>
              <Field id={`exp-${i}-company`} label={t('profile.company')}>
                <Input id={`exp-${i}-company`} value={e.company ?? ''} onChange={(ev) => setExp(i, { company: ev.target.value || null })} />
              </Field>
              <Field id={`exp-${i}-title`} label={t('profile.jobTitle')}>
                <Input id={`exp-${i}-title`} value={e.title ?? ''} onChange={(ev) => setExp(i, { title: ev.target.value || null })} />
              </Field>
              <Field id={`exp-${i}-start`} label={t('profile.start')}>
                <Input id={`exp-${i}-start`} placeholder="2022-01" value={e.start ?? ''} onChange={(ev) => setExp(i, { start: ev.target.value || null })} />
              </Field>
              <Field id={`exp-${i}-end`} label={t('profile.end')}>
                <Input id={`exp-${i}-end`} placeholder={t('profile.present')} value={e.end ?? ''} onChange={(ev) => setExp(i, { end: ev.target.value || null })} />
              </Field>
            </div>
            <Field id={`exp-${i}-desc`} label={t('profile.description')}>
              <Textarea id={`exp-${i}-desc`} rows={2} maxLength={2000} value={e.description ?? ''} onChange={(ev) => setExp(i, { description: ev.target.value || null })} />
            </Field>
            <Button variant="ghost" size="sm" className="self-start" onClick={() => setP({ ...p, experience: p.experience.filter((_, j) => j !== i) })}>
              <Trash2 size={14} strokeWidth={1.5} aria-hidden="true" />
              {t('profile.remove')}
            </Button>
          </fieldset>
        ))}
        {p.experience.length < 20 && (
          <Button
            size="sm"
            className="self-start"
            onClick={() => setP({ ...p, experience: [...p.experience, { company: null, title: null, start: null, end: null, description: null }] })}
          >
            <Plus size={14} strokeWidth={1.5} aria-hidden="true" />
            {t('profile.addExperience')}
          </Button>
        )}
      </Section>

      <Section title={t('profile.education')}>
        {p.education.map((e, i) => (
          <fieldset key={i} className="flex flex-col gap-3 rounded-card border border-line p-3.5">
            <legend className="sr-only">{t('profile.education')} {i + 1}</legend>
            <div className={grid}>
              <Field id={`edu-${i}-school`} label={t('profile.school')}>
                <Input id={`edu-${i}-school`} value={e.school ?? ''} onChange={(ev) => setEdu(i, { school: ev.target.value || null })} />
              </Field>
              <Field id={`edu-${i}-degree`} label={t('profile.degree')}>
                <Input id={`edu-${i}-degree`} value={e.degree ?? ''} onChange={(ev) => setEdu(i, { degree: ev.target.value || null })} />
              </Field>
              <Field id={`edu-${i}-field`} label={t('profile.field')}>
                <Input id={`edu-${i}-field`} value={e.field ?? ''} onChange={(ev) => setEdu(i, { field: ev.target.value || null })} />
              </Field>
              <div className="grid grid-cols-2 gap-3.5">
                <Field id={`edu-${i}-start`} label={t('profile.start')}>
                  <Input id={`edu-${i}-start`} placeholder="2016" value={e.start ?? ''} onChange={(ev) => setEdu(i, { start: ev.target.value || null })} />
                </Field>
                <Field id={`edu-${i}-end`} label={t('profile.end')}>
                  <Input id={`edu-${i}-end`} placeholder="2020" value={e.end ?? ''} onChange={(ev) => setEdu(i, { end: ev.target.value || null })} />
                </Field>
              </div>
            </div>
            <Button variant="ghost" size="sm" className="self-start" onClick={() => setP({ ...p, education: p.education.filter((_, j) => j !== i) })}>
              <Trash2 size={14} strokeWidth={1.5} aria-hidden="true" />
              {t('profile.remove')}
            </Button>
          </fieldset>
        ))}
        {p.education.length < 10 && (
          <Button
            size="sm"
            className="self-start"
            onClick={() => setP({ ...p, education: [...p.education, { school: null, degree: null, field: null, start: null, end: null }] })}
          >
            <Plus size={14} strokeWidth={1.5} aria-hidden="true" />
            {t('profile.addEducation')}
          </Button>
        )}
      </Section>

      <div className="sticky bottom-0 -mx-6 flex items-center gap-3 border-t border-line bg-white/95 px-6 py-3 backdrop-blur">
        <Button type="submit" variant="primary" disabled={save.isPending}>
          {t('profile.save')}
        </Button>
        <span role="status" className="text-[13px] text-muted">
          {save.isSuccess && t('profile.saved')}
          {save.isError && formError(save.error)}
        </span>
      </div>
    </form>
  )
}

function AnswerCard({ answer, onDone }: { answer?: BankAnswer; onDone?: () => void }) {
  const { t } = useTranslation()
  const formError = useFormError()
  const save = useSaveAnswer()
  const remove = useDeleteAnswer()
  const [question, setQuestion] = useState(answer?.question ?? '')
  const [text, setText] = useState(answer?.answer ?? '')
  const saved = !!answer?.id
  const id = answer?.id || 'new'
  const dirty = question !== (answer?.question ?? '') || text !== (answer?.answer ?? '')

  const onSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!question.trim() || !text.trim()) return
    save.mutate({ id: saved ? answer!.id : undefined, question: question.trim(), answer: text.trim() }, { onSuccess: () => onDone?.() })
  }

  return (
    <form onSubmit={onSubmit} className="flex flex-col gap-2.5 rounded-card border border-line p-3.5">
      <label htmlFor={`q-${id}`} className="sr-only">
        {t('profile.question')}
      </label>
      <Input id={`q-${id}`} value={question} maxLength={500} placeholder={t('profile.question')} onChange={(e) => setQuestion(e.target.value)} className="font-medium" />
      <label htmlFor={`a-${id}`} className="sr-only">
        {t('profile.answer')}
      </label>
      <Textarea id={`a-${id}`} rows={4} maxLength={5000} value={text} placeholder={t('profile.answerPlaceholder')} onChange={(e) => setText(e.target.value)} />
      <div className="flex items-center gap-2">
        <Button type="submit" size="sm" variant={dirty ? 'primary' : 'secondary'} disabled={!dirty || save.isPending || !question.trim() || !text.trim()}>
          {t('profile.save')}
        </Button>
        {saved ? (
          <Button size="sm" variant="ghost" disabled={remove.isPending} onClick={() => remove.mutate(answer!.id)}>
            <Trash2 size={14} strokeWidth={1.5} aria-hidden="true" />
            {t('profile.remove')}
          </Button>
        ) : (
          <Button size="sm" variant="ghost" onClick={onDone}>
            {t('profile.cancel')}
          </Button>
        )}
        <span role="status" className="text-[13px] text-danger">
          {save.isError && formError(save.error)}
        </span>
      </div>
    </form>
  )
}

const STARTERS = ['whyCompany', 'aboutYou', 'hardestProject', 'whyLeaving', 'strengths'] as const

function AnswerBank() {
  const { t } = useTranslation()
  const answers = useAnswers()
  const [draft, setDraft] = useState<string | null>(null)
  const list = answers.data ?? []
  const asked = new Set(list.map((a) => a.question.trim().toLowerCase()))

  return (
    <Section title={t('profile.bank')} hint={t('profile.bankHint')}>
      {list.map((a) => (
        // a new key after each save resets the card to what the server stored
        <AnswerCard key={`${a.id}-${a.updatedAt}`} answer={a} />
      ))}
      {draft !== null ? (
        <AnswerCard key={`draft-${draft}`} answer={{ id: '', question: draft, answer: '', createdAt: '', updatedAt: '' }} onDone={() => setDraft(null)} />
      ) : (
        list.length < 30 && (
          <div className="flex flex-wrap items-center gap-2">
            {STARTERS.map((k) => t(`profile.starters.${k}`))
              .filter((q) => !asked.has(q.toLowerCase()))
              .map((q) => (
                <Button key={q} size="sm" onClick={() => setDraft(q)}>
                  <Plus size={14} strokeWidth={1.5} aria-hidden="true" />
                  {q}
                </Button>
              ))}
            <Button size="sm" variant="ghost" onClick={() => setDraft('')}>
              <Plus size={14} strokeWidth={1.5} aria-hidden="true" />
              {t('profile.addAnswer')}
            </Button>
          </div>
        )
      )}
    </Section>
  )
}

export function ProfilePage() {
  const { t } = useTranslation()
  const profile = useProfile()
  return (
    <>
      <PageHeader title={t('profile.title')} />
      <div className="flex flex-col gap-10 p-6">
        {profile.data ? <ProfileForm initial={profile.data} /> : profile.isError ? <p role="alert">{t('errors.generic')}</p> : null}
        <div className="max-w-3xl">
          <AnswerBank />
        </div>
      </div>
    </>
  )
}
