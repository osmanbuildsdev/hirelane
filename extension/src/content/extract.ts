import { parseGeneric } from './parsers/generic'
import { parseJsonLd } from './parsers/jsonld'
import { kariyerNet } from './parsers/kariyernet'
import { linkedin } from './parsers/linkedin'
import { oneLine } from './text'
import type { CapturedJob, JobParser } from './types'

export const PARSERS: JobParser[] = [linkedin, kariyerNet]

const MAX_DESCRIPTION = 50_000

/** Fills only the fields that are still empty, so earlier (more reliable) sources win. */
function fill(target: Partial<CapturedJob>, from: Partial<CapturedJob>) {
  for (const [key, value] of Object.entries(from) as [keyof CapturedJob, unknown][]) {
    const empty = target[key] === undefined || target[key] === ''
    if (empty && value !== undefined && value !== '') (target as Record<string, unknown>)[key] = value
  }
}

/** Order of trust: JSON-LD, then the site's own parser, then generic page metadata. */
export function extractJob(doc: Document, href: string, selection = ''): CapturedJob {
  const url = new URL(href)
  const site = PARSERS.find((p) => p.matches(url))
  if (site?.isPosting && !site.isPosting(doc, url)) {
    return { url: url.href, title: '', companyName: '', location: '', description: '', source: site.parse(doc, url).source }
  }
  const job: Partial<CapturedJob> = {}
  // The site parser knows the canonical posting URL better than JSON-LD does.
  if (site) {
    const siteResult = site.parse(doc, url)
    if (siteResult.url) job.url = siteResult.url
    fill(job, parseJsonLd(doc))
    fill(job, siteResult)
  } else {
    fill(job, parseJsonLd(doc))
  }
  fill(job, parseGeneric(doc, url, selection))
  return {
    url: job.url ?? url.href,
    title: oneLine(job.title).slice(0, 200),
    companyName: oneLine(job.companyName).slice(0, 200),
    location: oneLine(job.location).slice(0, 200),
    description: (job.description ?? '').slice(0, MAX_DESCRIPTION),
    workMode: job.workMode,
    salaryMin: job.salaryMin,
    salaryMax: job.salaryMax,
    currency: job.currency,
    source: job.source,
  }
}
