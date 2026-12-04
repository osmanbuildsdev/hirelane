import { htmlToText, oneLine } from '../text'
import type { CapturedJob, WorkMode } from '../types'

type Json = Record<string, unknown>

const isObject = (v: unknown): v is Json => typeof v === 'object' && v !== null && !Array.isArray(v)
const asArray = <T>(v: T | T[] | undefined): T[] => (v === undefined ? [] : Array.isArray(v) ? v : [v])
const str = (v: unknown) => (typeof v === 'string' ? v : typeof v === 'number' ? String(v) : '')

function isJobPosting(node: Json) {
  return asArray(node['@type'] as string | string[]).some((t) => t === 'JobPosting')
}

/** Walks @graph, arrays and nested objects to find JobPosting nodes. */
function findPostings(value: unknown, out: Json[] = [], depth = 0): Json[] {
  if (depth > 6) return out
  if (Array.isArray(value)) value.forEach((v) => findPostings(v, out, depth + 1))
  else if (isObject(value)) {
    if (isJobPosting(value)) out.push(value)
    else Object.values(value).forEach((v) => findPostings(v, out, depth + 1))
  }
  return out
}

function location(posting: Json): string {
  for (const loc of asArray(posting.jobLocation as Json | Json[])) {
    const address = isObject(loc) ? loc.address : undefined
    if (isObject(address)) {
      const parts = [address.addressLocality, address.addressRegion, address.addressCountry]
        .map((p) => (isObject(p) ? str(p.name) : str(p)))
        .filter(Boolean)
      if (parts.length) return [...new Set(parts)].join(', ')
    }
  }
  return ''
}

function workMode(posting: Json): WorkMode | undefined {
  const type = asArray(posting.jobLocationType as string | string[]).join(' ').toUpperCase()
  if (type.includes('TELECOMMUTE')) return 'REMOTE'
  return undefined
}

function salary(posting: Json): Pick<CapturedJob, 'salaryMin' | 'salaryMax' | 'currency'> {
  const base = posting.baseSalary
  if (!isObject(base)) return {}
  const currency = str(base.currency).toUpperCase()
  const value = base.value
  const num = (v: unknown) => {
    const n = typeof v === 'number' ? v : Number.parseFloat(str(v))
    return Number.isFinite(n) && n >= 0 ? Math.round(n) : undefined
  }
  const min = isObject(value) ? (num(value.minValue) ?? num(value.value)) : num(value)
  const max = isObject(value) ? (num(value.maxValue) ?? num(value.value)) : num(value)
  return {
    salaryMin: min,
    salaryMax: max,
    currency: /^[A-Z]{3}$/.test(currency) ? currency : undefined,
  }
}

/** schema.org JobPosting embedded as JSON-LD. Works on most job boards and many careers sites. */
export function parseJsonLd(doc: Document): Partial<CapturedJob> {
  const postings: Json[] = []
  doc.querySelectorAll('script[type="application/ld+json"]').forEach((script) => {
    try {
      findPostings(JSON.parse(script.textContent ?? ''), postings)
    } catch {
      // Malformed JSON-LD is common; ignore that block.
    }
  })
  const posting = postings[0]
  if (!posting) return {}
  const org = posting.hiringOrganization
  return {
    title: oneLine(str(posting.title)),
    companyName: oneLine(isObject(org) ? str(org.name) : str(org)),
    location: location(posting),
    description: htmlToText(str(posting.description), doc),
    workMode: workMode(posting),
    ...salary(posting),
    url: str(posting.url) || undefined,
  }
}
