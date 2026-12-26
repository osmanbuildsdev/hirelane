import { oneLine } from '../content/text'
import type { FieldKind, FormField } from './types'

/** Marks HirePerch's own UI (the banner) so it is never scanned or filled. */
export const UI_ATTR = 'data-hireperch-ui'
export const ID_ATTR = 'data-hireperch-id'

const MAX_FIELDS = 150
const SKIP_INPUT_TYPES = new Set([
  'hidden', 'password', 'submit', 'button', 'reset', 'image', 'search', 'checkbox', 'range', 'color',
])

let counter = 0

function idFor(el: Element): string {
  let id = el.getAttribute(ID_ATTR)
  if (!id) {
    id = `f${++counter}-${Math.random().toString(36).slice(2, 7)}`
    el.setAttribute(ID_ATTR, id)
  }
  return id
}

/** Text of an element without the text of controls inside it (e.g. a label wrapping a select). */
function textOf(el: Element | null | undefined): string {
  if (!el) return ''
  const clone = el.cloneNode(true) as Element
  clone.querySelectorAll('input, select, textarea, option, script, style').forEach((n) => n.remove())
  return oneLine(clone.textContent)
}

function byIds(doc: Document, ids: string | null): string {
  if (!ids) return ''
  return ids
    .split(/\s+/)
    .map((id) => textOf(doc.getElementById(id)))
    .filter(Boolean)
    .join(' ')
}

function hidden(el: HTMLElement): boolean {
  if (el.closest('[hidden], [aria-hidden="true"]')) return true
  const view = el.ownerDocument.defaultView
  for (let node: HTMLElement | null = el; node; node = node.parentElement) {
    const style = view?.getComputedStyle(node)
    if (style && (style.display === 'none' || style.visibility === 'hidden')) return true
  }
  return false
}

function cleanLabel(s: string): string {
  return oneLine(s).replace(/\s*\*\s*$/, '').replace(/\s*:\s*$/, '').slice(0, 500)
}

/** The question a person reads next to a control. */
export function labelFor(el: HTMLElement): string {
  const doc = el.ownerDocument
  const control = el as HTMLInputElement
  const fromLabels = control.labels ? Array.from(control.labels).map(textOf).filter(Boolean).join(' ') : ''
  const candidates = [
    fromLabels,
    byIds(doc, el.getAttribute('aria-labelledby')),
    el.getAttribute('aria-label') ?? '',
  ]
  for (const c of candidates) if (c.trim()) return cleanLabel(c)

  // Frameworks often render <div><span>Question</span><input></div> without a <label>.
  // Stop at the first wrapper holding another control: its label belongs to that one.
  let node: HTMLElement | null = el
  for (let depth = 0; depth < 3 && node?.parentElement; depth++) {
    node = node.parentElement
    if (node.querySelectorAll('input:not([type="hidden"]), select, textarea').length > 1) break
    const labelLike = node.querySelector(':scope > label, :scope > legend, :scope > [class*="label" i]')
    const text = textOf(labelLike)
    if (text) return cleanLabel(text)
  }
  return cleanLabel(el.getAttribute('placeholder') ?? el.getAttribute('title') ?? '')
}

/** The question of a radio group: legend, group label, or the text around the choices. */
function groupLabel(radios: HTMLInputElement[]): string {
  const first = radios[0]!
  const group = first.closest('fieldset, [role="radiogroup"]')
  if (group) {
    const legend = group.querySelector('legend')
    const text =
      textOf(legend) || byIds(first.ownerDocument, group.getAttribute('aria-labelledby')) || (group.getAttribute('aria-label') ?? '')
    if (text) return cleanLabel(text)
  }
  // Walk up to the smallest element holding every choice and take its text minus the choices.
  let node: HTMLElement | null = first.parentElement
  while (node && !radios.every((r) => node!.contains(r))) node = node.parentElement
  for (let depth = 0; node && depth < 3; depth++, node = node.parentElement) {
    const clone = node.cloneNode(true) as HTMLElement
    clone.querySelectorAll('input, label').forEach((n) => n.remove())
    const text = oneLine(clone.textContent)
    if (text) return cleanLabel(text)
  }
  return ''
}

function optionLabel(radio: HTMLInputElement): string {
  const fromLabels = radio.labels ? Array.from(radio.labels).map(textOf).join(' ') : ''
  return oneLine(fromLabels || radio.getAttribute('aria-label') || radio.value)
}

function kindOf(el: Element): FieldKind | null {
  if (el instanceof HTMLTextAreaElement) return 'textarea'
  if (el instanceof HTMLSelectElement) return 'select'
  if (!(el instanceof HTMLInputElement)) return null
  const type = (el.getAttribute('type') ?? 'text').toLowerCase()
  if (SKIP_INPUT_TYPES.has(type)) return null
  if (type === 'radio' || type === 'file' || type === 'email' || type === 'tel' || type === 'url' || type === 'number' || type === 'date') return type
  return 'text'
}

function hintsOf(el: HTMLElement): string {
  return [el.getAttribute('name'), el.id, el.getAttribute('placeholder'), el.getAttribute('autocomplete')]
    .filter(Boolean)
    .join(' ')
    .slice(0, 300)
}

/** Every fillable control in the document, in page order. Radio groups become one field. */
export function scanForm(doc: Document): FormField[] {
  const fields: FormField[] = []
  const seenGroups = new Set<string>()
  const controls = doc.querySelectorAll<HTMLElement>('input, textarea, select')

  for (const el of Array.from(controls)) {
    if (fields.length >= MAX_FIELDS) break
    if (el.closest(`[${UI_ATTR}]`)) continue
    const kind = kindOf(el)
    if (!kind) continue
    const control = el as HTMLInputElement
    if (control.disabled || control.readOnly) continue
    // File inputs are usually hidden behind a styled button but still accept files.
    if (kind !== 'file' && hidden(el)) continue
    const hints = hintsOf(el)
    if (/captcha|honeypot/i.test(hints)) continue

    if (kind === 'radio') {
      const name = control.name
      const key = name || idFor(el)
      if (seenGroups.has(key)) continue
      seenGroups.add(key)
      const form = control.form ?? doc
      const radios = name
        ? Array.from(form.querySelectorAll<HTMLInputElement>('input[type="radio"]')).filter((r) => r.name === name)
        : [control]
      const id = idFor(radios[0]!)
      radios.forEach((r) => r.setAttribute(ID_ATTR, id))
      fields.push({
        id,
        kind,
        label: groupLabel(radios),
        hints,
        autocomplete: '',
        required: radios.some((r) => r.required),
        options: radios.map(optionLabel).filter(Boolean),
        filled: radios.some((r) => r.checked),
      })
      continue
    }

    let options: string[] | undefined
    let filled: boolean
    if (el instanceof HTMLSelectElement) {
      options = Array.from(el.options)
        .filter((o) => o.value !== '' && !o.disabled)
        .map((o) => oneLine(o.textContent))
        .filter(Boolean)
      filled = el.value !== '' && el.selectedIndex > 0
      if (el.multiple) continue
    } else if (kind === 'file') {
      filled = (control.files?.length ?? 0) > 0
    } else {
      filled = control.value.trim() !== ''
    }

    const maxLength = (el as HTMLInputElement).maxLength
    fields.push({
      id: idFor(el),
      kind,
      label: labelFor(el),
      hints,
      autocomplete: (el.getAttribute('autocomplete') ?? '').toLowerCase(),
      required: control.required || el.getAttribute('aria-required') === 'true',
      maxLength: maxLength > 0 ? maxLength : undefined,
      options,
      filled,
    })
  }
  return fields
}
