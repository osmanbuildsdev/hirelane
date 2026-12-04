import { clean, oneLine } from '../text'
import type { CapturedJob } from '../types'

const meta = (doc: Document, name: string) =>
  doc.querySelector<HTMLMetaElement>(`meta[property="${name}"], meta[name="${name}"]`)?.content ?? ''

/** Last resort on any page: Open Graph tags, the title, and whatever text the user selected. */
export function parseGeneric(doc: Document, url: URL, selection = ''): Partial<CapturedJob> {
  const canonical = doc.querySelector<HTMLLinkElement>('link[rel="canonical"]')?.href
  const title = oneLine(meta(doc, 'og:title') || doc.title).replace(/\s+[|·–-]\s+[^|·–-]+$/, '')
  return {
    url: canonical && /^https?:/.test(canonical) ? canonical : url.href,
    title,
    companyName: oneLine(meta(doc, 'og:site_name')),
    description: clean(selection) || clean(meta(doc, 'og:description') || meta(doc, 'description')),
  }
}
