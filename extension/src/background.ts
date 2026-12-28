import { planField } from './autofill/match'
import type { FillOp, FormField, Profile, ScanResult } from './autofill/types'
import type { CapturedJob } from './content/types'
import { ApiError, capture, fetchAiStatus, fetchAnswers, fetchDefaultResume, fetchProfile, LAST_CAPTURE, type AutofillQuestion } from './popup/api'
import { t } from './popup/i18n'
import { describe, isComplete, type QuickSaveOutcome } from './quicksave'

/**
 * Runs autofill for a tab. It lives in the service worker, not the popup, because the popup closes
 * as soon as the user clicks the page while the AI may still be writing.
 */

export type AutofillResult =
  | { ok: true; filled: number; questions: number }
  | { ok: false; error: 'noForm' | 'emptyProfile' | 'signedOut' | 'unreadable' | 'failed'; message?: string }

const CAPTURE_TTL_MS = 60 * 60 * 1000
const MAX_AI_QUESTIONS = 25

type FrameScan = { frameId: number; scan: ScanResult }

async function run<T>(call: (allFrames: boolean) => Promise<T>): Promise<T> {
  try {
    return await call(true)
  } catch {
    // A frame we may not touch can fail the whole call; the top frame alone still works.
    return call(false)
  }
}

async function scanTab(tabId: number): Promise<FrameScan[]> {
  await run((allFrames) => chrome.scripting.executeScript({ target: { tabId, allFrames }, files: ['autofill.js'] }))
  const results = await run((allFrames) =>
    chrome.scripting.executeScript({ target: { tabId, allFrames }, func: () => window.__hirePerchAutofill?.scan() ?? null }),
  )
  return results.flatMap((r) => (r.result ? [{ frameId: r.frameId, scan: r.result as ScanResult }] : []))
}

async function fillFrame(tabId: number, frameId: number, ops: FillOp[]): Promise<number> {
  if (ops.length === 0) return 0
  const [r] = await chrome.scripting.executeScript({
    target: { tabId, frameIds: [frameId] },
    func: (o: FillOp[]) => window.__hirePerchAutofill?.fill(o) ?? 0,
    args: [ops],
  })
  return (r?.result as number | undefined) ?? 0
}

async function banner(tabId: number, text: string, tone: 'info' | 'ok' | 'warn', hideAfterMs = 0) {
  await chrome.scripting
    .executeScript({
      target: { tabId, frameIds: [0] },
      func: (s: string, k: 'info' | 'ok' | 'warn', ms: number) => window.__hirePerchAutofill?.banner(s, k, ms || undefined),
      args: [text, tone, hideAfterMs],
    })
    .catch(() => undefined)
}

function isEmpty(p: Profile): boolean {
  return Object.entries(p).every(([, v]) => v == null || v === '' || (Array.isArray(v) && v.length === 0))
}

async function toBase64(blob: Blob): Promise<string> {
  const bytes = new Uint8Array(await blob.arrayBuffer())
  let bin = ''
  for (let i = 0; i < bytes.length; i += 0x8000) bin += String.fromCharCode(...bytes.subarray(i, i + 0x8000))
  return btoa(bin)
}

/** The application saved from the posting page shortly before, if the form is on another site. */
async function recentCapture(): Promise<string | undefined> {
  const data = await chrome.storage.session.get(LAST_CAPTURE).catch(() => ({}) as Record<string, unknown>)
  const last = (data as Record<string, { id: string; at: number } | undefined>)[LAST_CAPTURE]
  return last && Date.now() - last.at < CAPTURE_TTL_MS ? last.id : undefined
}

export async function autofill(tabId: number): Promise<AutofillResult> {
  let frames: FrameScan[]
  try {
    frames = await scanTab(tabId)
  } catch {
    return { ok: false, error: 'unreadable' }
  }
  const all: { frameId: number; field: FormField }[] = frames.flatMap((f) => f.scan.fields.map((field) => ({ frameId: f.frameId, field })))
  if (all.length === 0) return { ok: false, error: 'noForm' }

  try {
    const profile = await fetchProfile()
    if (isEmpty(profile)) return { ok: false, error: 'emptyProfile' }

    // 1. Everything the profile answers directly, no AI involved.
    const direct = new Map<number, FillOp[]>()
    const open: { frameId: number; field: FormField }[] = []
    const wantsResume: { frameId: number; id: string }[] = []
    for (const item of all) {
      const plan = planField(item.field, profile)
      if (plan.action === 'profile') {
        const ops = direct.get(item.frameId) ?? []
        ops.push({ id: item.field.id, value: plan.value, source: 'profile' })
        direct.set(item.frameId, ops)
      } else if (plan.action === 'ai') open.push(item)
      else if (plan.action === 'resume') wantsResume.push({ frameId: item.frameId, id: item.field.id })
    }

    if (wantsResume.length > 0) {
      const resume = await fetchDefaultResume().catch(() => null)
      if (resume) {
        const file = { name: resume.name, type: 'application/pdf', base64: await toBase64(resume.blob) }
        for (const r of wantsResume) {
          const ops = direct.get(r.frameId) ?? []
          ops.push({ id: r.id, file, source: 'profile' })
          direct.set(r.frameId, ops)
        }
      }
    }

    let filled = 0
    for (const [frameId, ops] of direct) filled += await fillFrame(tabId, frameId, ops).catch(() => 0)

    if (open.length === 0) {
      await banner(tabId, filled ? t('bannerDone', { n: filled }) : t('bannerNothing'), filled ? 'ok' : 'warn')
      return { ok: true, filled, questions: 0 }
    }

    // 2. Open questions: tailored to this posting by the AI on the user's own server.
    const ai = await fetchAiStatus().catch(() => ({ enabled: false, local: false }))
    if (!ai.enabled) {
      await banner(tabId, t('bannerNoAi', { n: filled, q: open.length }), 'warn')
      return { ok: true, filled, questions: 0 }
    }
    await banner(tabId, t('bannerFilling', { n: filled, q: open.length }), 'info')

    const top = frames.find((f) => f.frameId === 0) ?? frames[0]!
    const job = top.scan.job
    const asked = open.slice(0, MAX_AI_QUESTIONS)
    const questions: AutofillQuestion[] = asked.map(({ field }) => ({
      id: field.id,
      label: field.label,
      type: field.kind,
      maxLength: field.maxLength,
      options: field.options,
    }))
    // A form on a careers site rarely carries the posting; use the one saved just before.
    const applicationId = job.description.length < 200 ? await recentCapture() : undefined

    let result
    try {
      result = await fetchAnswers({ applicationId, job, questions })
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) throw e
      const message = e instanceof Error ? e.message : String(e)
      await banner(tabId, t('bannerAiFailed', { n: filled, error: message }), 'warn')
      return { ok: true, filled, questions: 0 }
    }

    const frameOf = new Map(asked.map((a) => [a.field.id, a.frameId]))
    const aiOps = new Map<number, FillOp[]>()
    for (const a of result.answers) {
      const frameId = frameOf.get(a.id)
      if (frameId === undefined || !a.answer) continue
      const ops = aiOps.get(frameId) ?? []
      ops.push({ id: a.id, value: a.answer, source: 'ai', low: a.confidence === 'low' })
      aiOps.set(frameId, ops)
    }
    let answered = 0
    for (const [frameId, ops] of aiOps) answered += await fillFrame(tabId, frameId, ops).catch(() => 0)

    await banner(tabId, t('bannerDone', { n: filled + answered }), 'ok')
    return { ok: true, filled: filled + answered, questions: answered }
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) return { ok: false, error: 'signedOut' }
    return { ok: false, error: 'failed', message: e instanceof Error ? e.message : String(e) }
  }
}

chrome.runtime.onMessage.addListener((msg: { type?: string; tabId?: number }, sender, sendResponse) => {
  // Only the popup may ask: it is an extension page, so the message carries no tab.
  if (sender.id !== chrome.runtime.id || sender.tab) return false
  if (msg?.type !== 'hireperch.autofill' || typeof msg.tabId !== 'number') return false
  void autofill(msg.tabId).then(sendResponse)
  return true // keeps the channel open for the async answer
})

/** Reads the posting on the tab with the same content script the popup uses. */
async function readPosting(tabId: number): Promise<CapturedJob | null> {
  await chrome.scripting.executeScript({ target: { tabId }, files: ['content.js'] })
  const [r] = await chrome.scripting.executeScript({ target: { tabId }, func: () => window.__hirePerchCapture })
  const value = r?.result as CapturedJob | { error: string } | undefined
  return value && !('error' in value) ? value : null
}

async function saveTab(tabId: number): Promise<QuickSaveOutcome> {
  let job: CapturedJob | null
  try {
    job = await readPosting(tabId)
  } catch {
    return { kind: 'unreadable' }
  }
  if (!isComplete(job)) return { kind: 'incomplete' }
  try {
    const result = await capture(job)
    await chrome.storage.session.set({ [LAST_CAPTURE]: { id: result.application.id, at: Date.now() } }).catch(() => undefined)
    return { kind: result.created ? 'saved' : 'already', job }
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) return { kind: 'signedOut' }
    return { kind: 'failed', message: e instanceof Error ? e.message : String(e) }
  }
}

/** Saves without the popup and reports in the page corner and on the toolbar icon. */
export async function quickSave(tabId: number): Promise<QuickSaveOutcome> {
  const outcome = await saveTab(tabId)
  const notice = describe(outcome)
  const badge = notice?.badge ?? '!'
  await chrome.action.setBadgeBackgroundColor({ tabId, color: notice?.tone === 'ok' ? '#1E6B52' : '#C2410C' }).catch(() => undefined)
  await chrome.action.setBadgeText({ tabId, text: badge }).catch(() => undefined)
  setTimeout(() => void chrome.action.setBadgeText({ tabId, text: '' }).catch(() => undefined), 4000)
  if (notice) {
    await chrome.scripting.executeScript({ target: { tabId, frameIds: [0] }, files: ['autofill.js'] }).catch(() => undefined)
    // A save notice is a confirmation, not something to act on: let it go away by itself.
    await banner(tabId, t(notice.key, notice.vars), notice.tone, notice.tone === 'ok' ? 5000 : 8000)
  }
  return outcome
}

const MENU_SAVE = 'hireperch.save'
const MENU_FILL = 'hireperch.fill'

chrome.runtime.onInstalled.addListener(() => {
  chrome.contextMenus.removeAll(() => {
    chrome.contextMenus.create({ id: MENU_SAVE, title: t('menuSave'), contexts: ['page', 'selection', 'link'] })
    chrome.contextMenus.create({ id: MENU_FILL, title: t('menuFill'), contexts: ['page', 'editable'] })
  })
})

// Clicking a menu item or pressing a shortcut grants activeTab for that tab, like the popup does.
chrome.contextMenus.onClicked.addListener((info, tab) => {
  if (!tab?.id) return
  if (info.menuItemId === MENU_SAVE) void quickSave(tab.id)
  else if (info.menuItemId === MENU_FILL) void autofill(tab.id)
})

chrome.commands.onCommand.addListener((command, tab) => {
  if (!tab?.id) return
  if (command === 'save-posting') void quickSave(tab.id)
  else if (command === 'fill-form') void autofill(tab.id)
})
