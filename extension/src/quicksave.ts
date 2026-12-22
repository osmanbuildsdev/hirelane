import type { CapturedJob } from './content/types'

/**
 * Saving a posting without opening the popup: from the keyboard shortcut or the right-click menu.
 * Both grant activeTab for the current tab, so this needs no extra host permission. The page gets
 * a short notice instead of the popup's review form.
 */

export type QuickSaveOutcome =
  | { kind: 'saved' | 'already'; job: Pick<CapturedJob, 'title' | 'companyName'> }
  | { kind: 'incomplete' | 'signedOut' | 'unreadable' }
  | { kind: 'failed'; message: string }

export type Notice = {
  key: 'quickSaved' | 'quickAlready' | 'quickIncomplete' | 'quickSignedOut' | 'quickFailed'
  vars: Record<string, string>
  tone: 'ok' | 'warn'
  /** Text for the toolbar icon badge; also the only feedback when the page cannot be scripted. */
  badge: string
}

/** A posting is worth saving without review only when both the role and the company were read. */
export function isComplete(job: CapturedJob | null | undefined): job is CapturedJob {
  return !!job && job.title.trim() !== '' && job.companyName.trim() !== ''
}

export function describe(outcome: QuickSaveOutcome): Notice | null {
  switch (outcome.kind) {
    case 'saved':
    case 'already':
      return {
        key: outcome.kind === 'saved' ? 'quickSaved' : 'quickAlready',
        vars: { job: `${outcome.job.title} · ${outcome.job.companyName}` },
        tone: 'ok',
        badge: '✓',
      }
    case 'incomplete':
      return { key: 'quickIncomplete', vars: {}, tone: 'warn', badge: '!' }
    case 'signedOut':
      return { key: 'quickSignedOut', vars: {}, tone: 'warn', badge: '!' }
    case 'failed':
      return { key: 'quickFailed', vars: { error: outcome.message }, tone: 'warn', badge: '!' }
    case 'unreadable':
      return null
  }
}
