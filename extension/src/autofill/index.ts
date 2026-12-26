import { extractJob } from '../content/extract'
import { applyFills, showBanner } from './fill'
import { scanForm } from './scan'
import type { FillOp, ScanResult } from './types'

declare global {
  interface Window {
    __hirePerchAutofill?: {
      scan(): ScanResult
      fill(ops: FillOp[]): number
      banner(text: string, tone?: 'info' | 'ok' | 'warn', hideAfterMs?: number): void
    }
  }
}

// Injected by the background worker with chrome.scripting.executeScript, only after the user
// clicks "Fill this form" in the popup. It reads and fills the page; it sends nothing anywhere.
window.__hirePerchAutofill ??= {
  scan() {
    let job: ScanResult['job'] = { url: location.href, title: '', companyName: '', description: '' }
    try {
      const j = extractJob(document, location.href)
      job = { url: j.url, title: j.title, companyName: j.companyName, description: j.description }
    } catch {
      // A form without a readable posting is still worth filling.
    }
    return { fields: scanForm(document), job }
  },
  fill: (ops) => applyFills(document, ops),
  banner: (text, tone, hideAfterMs) => showBanner(document, text, tone, hideAfterMs),
}
