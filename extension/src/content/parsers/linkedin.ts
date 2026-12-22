import { elementToText, oneLine, textOf } from '../text'
import type { JobParser } from '../types'

/**
 * Signed-in LinkedIn titles the tab "Role | Company | LinkedIn", sometimes with a "(3) "
 * notification prefix. Search and feed pages have fewer parts and are ignored.
 */
export function fromTabTitle(title: string): { title?: string; companyName?: string } {
  const parts = oneLine(title)
    .replace(/^\(\d+\+?\)\s*/, '')
    .split(/\s+\|\s+/)
  if (parts.length < 3 || parts[parts.length - 1] !== 'LinkedIn') return {}
  return { title: parts[0], companyName: parts[1] }
}

/** First company link in the job's top card (or main content), by its stable /company/ URL. */
function companyLink(doc: Document): string {
  const scopes = ['.job-details-jobs-unified-top-card__container--two-pane', '.jobs-unified-top-card', '.top-card-layout', 'main']
  for (const scope of scopes) {
    const root = doc.querySelector(scope)
    if (!root) continue
    for (const a of root.querySelectorAll<HTMLAnchorElement>('a[href*="/company/"]')) {
      const text = oneLine(a.textContent)
      if (text) return text
    }
  }
  return ''
}

/** The job card on the right of the split view, or the top of a /jobs/view/ page. */
const TITLE_SELECTORS = [
  '.job-details-jobs-unified-top-card__job-title h1',
  '.job-details-jobs-unified-top-card__job-title',
  '.jobs-unified-top-card__job-title',
  '.jobs-details-top-card__job-title',
  '.top-card-layout__title',
]

const DESCRIPTION_SELECTORS = [
  '#job-details',
  '.jobs-description__content',
  '.jobs-description-content__text',
  '.jobs-box__html-content',
  '.show-more-less-html__markup',
  '[class*="jobs-description"]',
]

const JOB_ID = /\/jobs\/view\/(?:[^/?#]*-)?(\d+)/

/**
 * The id of the posting the detail pane is showing, from the link on its title. In the split view
 * the address changes the moment you click another job, but the pane loads a second later; reading
 * in between used to pair the new id with the old job's title, company and text.
 */
export function paneJobId(doc: Document): string | undefined {
  for (const sel of TITLE_SELECTORS) {
    const link = doc.querySelector(`${sel} a[href*="/jobs/view/"], a${sel}[href*="/jobs/view/"]`)
    const id = link?.getAttribute('href')?.match(JOB_ID)?.[1]
    if (id) return id
  }
  return undefined
}

/**
 * LinkedIn job pages: public (/jobs/view/<id>) and the signed-in split view (?currentJobId=<id>).
 * Class names change often, so each field has several selectors and then a fallback that does not
 * depend on classes: the tab title, the /company/ link and the long-lived #job-details id.
 */
export const linkedin: JobParser = {
  name: 'linkedin',
  matches: (url) => /(^|\.)linkedin\.com$/.test(url.hostname) && url.pathname.startsWith('/jobs'),
  isPosting(doc, url) {
    return (
      url.pathname.startsWith('/jobs/view/') ||
      !!paneJobId(doc) ||
      !!textOf(doc, TITLE_SELECTORS) ||
      !!fromTabTitle(doc.title).title ||
      !!doc.querySelector(DESCRIPTION_SELECTORS.join(', '))
    )
  },
  parse(doc, url) {
    // What the pane shows wins over the address bar, so the saved id always matches the saved text.
    const id = paneJobId(doc) ?? url.searchParams.get('currentJobId') ?? url.pathname.match(JOB_ID)?.[1]
    const tab = fromTabTitle(doc.title)
    const description = doc.querySelector(DESCRIPTION_SELECTORS.join(', '))
    // A bare <h1> is the posting's title only on a posting page; on search pages it is the results heading.
    const titles = url.pathname.startsWith('/jobs/view/') ? [...TITLE_SELECTORS, 'main h1'] : TITLE_SELECTORS
    return {
      url: id ? `https://www.linkedin.com/jobs/view/${id}/` : undefined,
      title: textOf(doc, titles) || tab.title,
      companyName:
        textOf(doc, [
          '.job-details-jobs-unified-top-card__company-name a',
          '.job-details-jobs-unified-top-card__company-name',
          '.jobs-unified-top-card__company-name',
          '.topcard__org-name-link',
          '.top-card-layout__second-subline a',
        ]) ||
        companyLink(doc) ||
        tab.companyName,
      location: textOf(doc, [
        '.job-details-jobs-unified-top-card__primary-description-container .tvm__text',
        '.job-details-jobs-unified-top-card__tertiary-description-container .tvm__text',
        '.jobs-unified-top-card__bullet',
        '.topcard__flavor--bullet',
      ]),
      description: description ? elementToText(description) : undefined,
      source: 'LINKEDIN',
    }
  },
}
