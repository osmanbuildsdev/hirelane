import { extractJob } from './extract'

declare global {
  interface Window {
    __hirePerchCapture?: ReturnType<typeof extractJob> | { error: string }
  }
}

// Injected by the popup with chrome.scripting.executeScript, only when the user opens it.
// The result is read back by a second executeScript call in the same isolated world.
try {
  window.__hirePerchCapture = extractJob(document, location.href, window.getSelection()?.toString() ?? '')
} catch (e) {
  window.__hirePerchCapture = { error: e instanceof Error ? e.message : String(e) }
}
