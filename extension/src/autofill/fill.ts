import { norm } from './match'
import { ID_ATTR, UI_ATTR } from './scan'
import type { FillOp } from './types'

const COLORS = { profile: '#1e6b52', ai: '#c98a00', low: '#c2410c' } as const

/**
 * Sets a value the way typing would, so React, Vue and Angular forms notice it: the native setter
 * bypasses framework wrappers, then input and change events fire.
 */
function setValue(el: HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement, value: string) {
  const proto = Object.getPrototypeOf(el) as object
  const setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set
  if (setter) setter.call(el, value)
  else el.value = value
  el.dispatchEvent(new Event('input', { bubbles: true }))
  el.dispatchEvent(new Event('change', { bubbles: true }))
  el.dispatchEvent(new Event('blur', { bubbles: false }))
}

function mark(el: HTMLElement, op: FillOp) {
  const color = op.source === 'profile' ? COLORS.profile : op.low ? COLORS.low : COLORS.ai
  el.style.outline = `2px solid ${color}`
  el.style.outlineOffset = '2px'
  el.setAttribute('data-hireperch-filled', op.source)
  // The highlight goes away once the user edits the field themselves.
  el.addEventListener(
    'input',
    (e) => {
      if (e.isTrusted) {
        el.style.outline = ''
        el.style.outlineOffset = ''
      }
    },
    { passive: true },
  )
}

function base64ToBytes(b64: string): Uint8Array<ArrayBuffer> {
  const bin = atob(b64)
  const bytes = new Uint8Array(new ArrayBuffer(bin.length))
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i)
  return bytes
}

function fillOne(doc: Document, op: FillOp): boolean {
  const els = Array.from(doc.querySelectorAll<HTMLElement>(`[${ID_ATTR}="${CSS.escape(op.id)}"]`)).filter(
    (el) => !el.closest(`[${UI_ATTR}]`),
  )
  const el = els[0]
  if (!el) return false

  if (el instanceof HTMLInputElement && el.type === 'radio') {
    const radios = els as HTMLInputElement[]
    if (radios.some((r) => r.checked) || !op.value) return false
    const want = norm(op.value)
    const target = radios.find((r) => {
      const text = r.labels ? Array.from(r.labels).map((l) => l.textContent ?? '').join(' ') : ''
      return norm(text || r.getAttribute('aria-label') || r.value) === want
    })
    if (!target) return false
    target.click()
    if (!target.checked) {
      target.checked = true
      target.dispatchEvent(new Event('change', { bubbles: true }))
    }
    mark(target.closest('fieldset, [role="radiogroup"]') ?? target.parentElement ?? target, op)
    return true
  }

  if (el instanceof HTMLInputElement && el.type === 'file') {
    if (!op.file || (el.files?.length ?? 0) > 0 || typeof DataTransfer === 'undefined') return false
    const file = new File([base64ToBytes(op.file.base64)], op.file.name, { type: op.file.type })
    const transfer = new DataTransfer()
    transfer.items.add(file)
    el.files = transfer.files
    el.dispatchEvent(new Event('input', { bubbles: true }))
    el.dispatchEvent(new Event('change', { bubbles: true }))
    mark(el.parentElement ?? el, op)
    return true
  }

  if (op.value == null || op.value === '') return false

  if (el instanceof HTMLSelectElement) {
    if (el.value !== '' && el.selectedIndex > 0) return false
    const want = norm(op.value)
    const option = Array.from(el.options).find((o) => norm(o.textContent ?? '') === want || norm(o.value) === want)
    if (!option) return false
    setValue(el, option.value)
    mark(el, op)
    return true
  }

  if (el instanceof HTMLInputElement || el instanceof HTMLTextAreaElement) {
    // Something the user typed in the meantime always wins.
    if (el.value.trim() !== '') return false
    setValue(el, op.value)
    mark(el, op)
    return true
  }
  return false
}

/** Applies fills and returns how many fields actually changed. */
export function applyFills(doc: Document, ops: FillOp[]): number {
  let n = 0
  for (const op of ops) {
    try {
      if (fillOne(doc, op)) n++
    } catch {
      // One odd field must not stop the rest.
    }
  }
  return n
}

/** A small notice in the page corner, in its own shadow root so page styles cannot break it. */
let hideTimer: ReturnType<typeof setTimeout> | undefined

/**
 * @param hideAfterMs remove the notice after this long; without it the notice stays until closed,
 *   which is right for autofill, where the user must read it before submitting
 */
export function showBanner(doc: Document, text: string, tone: 'info' | 'ok' | 'warn' = 'info', hideAfterMs?: number) {
  let host = doc.getElementById('hireperch-banner')
  if (!host) {
    host = doc.createElement('div')
    host.id = 'hireperch-banner'
    host.setAttribute(UI_ATTR, '')
    host.style.cssText = 'position:fixed;right:16px;bottom:16px;z-index:2147483647;max-width:360px'
    const root = host.attachShadow({ mode: 'open' })
    root.innerHTML = `
      <style>
        .box{display:flex;gap:10px;align-items:flex-start;padding:12px 14px;border-radius:8px;
          font:13px/1.45 system-ui,-apple-system,'Segoe UI',sans-serif;color:#1c1b19;background:#fff;
          border:1px solid #dad7d0;box-shadow:0 6px 24px rgba(0,0,0,.14)}
        .box.ok{border-color:#a9cbbe}.box.warn{border-color:#e8c98d;background:#fffaf0}
        .logo{flex:none;width:20px;height:20px;display:grid}
        p{margin:0;flex:1;white-space:pre-line}
        button{flex:none;border:0;background:none;color:#6b6862;cursor:pointer;font-size:16px;line-height:1;padding:0 2px}
        button:hover{color:#1c1b19}
      </style>
      <div class="box" role="status"><span class="logo" aria-hidden="true"><svg width="20" height="20" viewBox="0 0 512 512"><rect width="512" height="512" rx="112" fill="#1E6B52"/><path fill="#FAFAF9" fill-rule="evenodd" d="M138 372V184A112 112 0 0 1 354 142L430 190L356 222A112 112 0 0 1 214 290V372ZM250 144a40 40 0 1 0 .1 0Z"/><path fill="#5FE0B5" d="M113 390H399a21 21 0 0 1 0 42H113a21 21 0 0 1 0-42Z"/></svg></span><p></p>
        <button type="button" aria-label="Close">×</button></div>`
    root.querySelector('button')!.addEventListener('click', () => host!.remove())
    doc.body.append(host)
  }
  const root = host.shadowRoot!
  root.querySelector('.box')!.className = `box ${tone}`
  root.querySelector('p')!.textContent = text
  clearTimeout(hideTimer)
  if (hideAfterMs) {
    const shown = host
    hideTimer = setTimeout(() => shown.remove(), hideAfterMs)
  }
}
