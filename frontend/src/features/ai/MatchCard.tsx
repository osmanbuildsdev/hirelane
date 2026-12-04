import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'
import { useFormError } from '@/features/auth/useFormError'
import type { Application } from '@/features/applications/types'
import { useResumes } from '@/features/resumes/queries'
import { formatDateTime } from '@/lib/format'
import { useAiStatus, useLatestMatch, useRunMatch } from './api'

const R = 38
const CIRCUMFERENCE = 2 * Math.PI * R

function ScoreRing({ score }: { score: number }) {
  const { t } = useTranslation()
  const color = score >= 75 ? '#1E6B52' : score >= 55 ? '#C27C0E' : '#9A968D'
  return (
    <svg width="88" height="88" viewBox="0 0 88 88" role="img" aria-label={t('match.scoreLabel', { score })}>
      <circle cx="44" cy="44" r={R} fill="none" stroke="#EDEBE7" strokeWidth="7" />
      <circle
        cx="44"
        cy="44"
        r={R}
        fill="none"
        stroke={color}
        strokeWidth="7"
        strokeLinecap="round"
        strokeDasharray={`${(score / 100) * CIRCUMFERENCE} ${CIRCUMFERENCE}`}
        transform="rotate(-90 44 44)"
      />
      <text x="44" y="51" textAnchor="middle" fontFamily="IBM Plex Mono, monospace" fontSize="22" fontWeight="500" fill="#1C1B19">
        {score}
      </text>
    </svg>
  )
}

function verdict(score: number) {
  return score >= 75 ? 'match.strong' : score >= 55 ? 'match.partial' : 'match.weak'
}

export function MatchCard({ app }: { app: Application }) {
  const { t, i18n } = useTranslation()
  const status = useAiStatus()
  const resumes = useResumes()
  const enabled = status.data?.enabled ?? false
  const latest = useLatestMatch(app.id, enabled)
  const run = useRunMatch(app.id)
  const toMessage = useFormError()

  if (!enabled) return null

  const resumeId = app.resumeId ?? resumes.data?.find((r) => r.isDefault)?.id
  const resume = resumes.data?.find((r) => r.id === resumeId)
  const result = latest.data
  // An older result for another résumé is still shown, labelled with the résumé it used.
  const resultResume = result ? resumes.data?.find((r) => r.id === result.resumeId) : undefined

  let body
  if (!app.description?.trim()) {
    body = <p className="px-4 py-3.5 text-[13px] text-muted">{t('match.needsDescription')}</p>
  } else if (!resumeId) {
    body = (
      <p className="px-4 py-3.5 text-[13px] text-muted">
        <Link to="/resumes" className="text-accent hover:underline">
          {t('match.needsResume')}
        </Link>
      </p>
    )
  } else if (!result) {
    body = (
      <div className="flex flex-wrap items-center gap-3 px-4 py-3.5">
        <p className="m-0 min-w-[200px] flex-1 text-[13px] text-ink-2">{t('match.intro')}</p>
        <Button variant="primary" size="sm" disabled={run.isPending} onClick={() => run.mutate({ resumeId })}>
          {run.isPending ? t('match.running') : t('match.run')}
        </Button>
      </div>
    )
  } else {
    body = (
      <>
        <div className="flex flex-wrap gap-5 p-4">
          <div className="flex w-24 flex-col items-center gap-1.5">
            <ScoreRing score={result.score} />
            <span className="text-xs font-semibold text-ink-2">{t(verdict(result.score))}</span>
          </div>
          <div className="flex min-w-0 flex-[1_1_300px] flex-col gap-3">
            {result.matchedKeywords.length > 0 && (
              <div className="flex flex-col gap-1.5">
                <span className="text-xs font-semibold tracking-wide text-muted uppercase">{t('match.matched')}</span>
                <ul className="flex flex-wrap gap-1.5">
                  {result.matchedKeywords.map((k) => (
                    <li key={k} className="inline-flex h-6 items-center rounded-[5px] bg-accent-tint px-2 text-xs font-medium text-accent-ink">
                      {k}
                    </li>
                  ))}
                </ul>
              </div>
            )}
            {result.missingKeywords.length > 0 && (
              <div className="flex flex-col gap-1.5">
                <span className="text-xs font-semibold tracking-wide text-muted uppercase">{t('match.missing')}</span>
                <ul className="flex flex-wrap gap-1.5">
                  {result.missingKeywords.map((k) => (
                    <li key={k} className="inline-flex h-6 items-center rounded-[5px] border border-dashed border-[#E9B79B] bg-white px-2 text-xs font-medium text-[#9A3412]">
                      {k}
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </div>
        </div>
        {result.suggestions.length > 0 && (
          <ol className="m-0 flex list-decimal flex-col gap-1.5 pr-4 pb-4 pl-9 text-[13px] text-[#3A3834]">
            {result.suggestions.map((s) => (
              <li key={s}>{s}</li>
            ))}
          </ol>
        )}
        <p className="m-0 border-t border-line px-4 py-2.5 text-xs text-muted">
          {t('match.ranOn', { model: result.model, date: formatDateTime(result.createdAt, i18n.language) })}
          {status.data?.local && ` · ${t('match.local')}`}
        </p>
      </>
    )
  }

  const against = resultResume?.label ?? resume?.label
  return (
    <section aria-label={t('match.title')} className="mx-6 mb-5 rounded-panel border border-line">
      <div className="flex items-center gap-2.5 border-b border-line px-4 py-3">
        <h3 className="text-sm font-semibold">{t('match.title')}</h3>
        {against && <span className="truncate text-xs text-muted">{t('match.against', { resume: against })}</span>}
        <span className="flex-1" />
        {result && (
          <Button size="sm" className="h-7" disabled={run.isPending} onClick={() => run.mutate({ resumeId, force: true })}>
            {run.isPending ? t('match.running') : t('match.rerun')}
          </Button>
        )}
      </div>
      {run.isError && (
        <p role="alert" className="mx-4 mt-3 rounded-control bg-warn-tint px-3 py-2 text-[13px] text-warn-ink">
          {toMessage(run.error)}
        </p>
      )}
      <div aria-live="polite" aria-busy={run.isPending}>
        {body}
      </div>
    </section>
  )
}
