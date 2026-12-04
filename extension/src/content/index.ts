import { extractJob } from './extract'

declare global {
  interface Window {
    __hirelaneCapture?: ReturnType<typeof extractJob> | { error: string }
  }
}

// Injected by the popup with chrome.scripting.executeScript, only when the user opens it.
// The result is read back by a second executeScript call in the same isolated world.
try {
  window.__hirelaneCapture = extractJob(document, location.href, window.getSelection()?.toString() ?? '')
} catch (e) {
  window.__hirelaneCapture = { error: e instanceof Error ? e.message : String(e) }
}
