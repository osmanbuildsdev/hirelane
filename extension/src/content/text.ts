const BLOCK = new Set(['P', 'DIV', 'LI', 'UL', 'OL', 'BR', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'SECTION', 'TR'])

/** Readable plain text from HTML: keeps paragraph and list breaks, drops markup and scripts. */
export function htmlToText(html: string, doc: Document = document): string {
  const container = doc.createElement('div')
  // DOMParser does not execute scripts; it is safe for untrusted markup.
  const parsed = new DOMParser().parseFromString(html, 'text/html')
  container.append(...Array.from(parsed.body.childNodes))
  return elementToText(container)
}

export function elementToText(el: Element): string {
  const parts: string[] = []
  const walk = (node: Node) => {
    if (node.nodeType === Node.TEXT_NODE) {
      parts.push(node.textContent ?? '')
      return
    }
    if (!(node instanceof Element) || node.tagName === 'SCRIPT' || node.tagName === 'STYLE') return
    const block = BLOCK.has(node.tagName)
    if (block) parts.push('\n')
    if (node.tagName === 'LI') parts.push('• ')
    node.childNodes.forEach(walk)
    if (block) parts.push('\n')
  }
  walk(el)
  return clean(parts.join(''))
}

export function clean(s: string | null | undefined): string {
  return (s ?? '')
    .replace(/\u00a0/g, ' ')
    .replace(/[ \t]+/g, ' ')
    .replace(/ *\n */g, '\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim()
}

export function oneLine(s: string | null | undefined): string {
  return clean(s).replace(/\s+/g, ' ')
}

export function textOf(doc: Document, selectors: string[]): string {
  for (const sel of selectors) {
    const el = doc.querySelector(sel)
    const text = el ? oneLine(el.textContent) : ''
    if (text) return text
  }
  return ''
}
