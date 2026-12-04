import { elementToText, textOf } from '../text'
import type { JobParser } from '../types'

/**
 * Kariyer.net job detail pages (/is-ilani/...). These pages usually embed JobPosting JSON-LD,
 * which wins; the selectors below only fill gaps.
 */
export const kariyerNet: JobParser = {
  name: 'kariyer.net',
  matches: (url) => /(^|\.)kariyer\.net$/.test(url.hostname) && url.pathname.startsWith('/is-ilani'),
  parse(doc) {
    const description = doc.querySelector('[class*="job-detail-content"], [class*="qualification-content"], .job-detail')
    return {
      title: textOf(doc, ['h1[class*="job-title"]', '[class*="job-title"] h1', 'h1']),
      companyName: textOf(doc, ['[class*="company-name"] a', '[class*="company-name"]']),
      location: textOf(doc, ['[class*="job-location"]', '[class*="location"]']),
      description: description ? elementToText(description) : undefined,
      source: 'KARIYER_NET',
    }
  },
}
