import { elementToText, textOf } from '../text'
import type { JobParser } from '../types'

/**
 * LinkedIn job pages: public (/jobs/view/<id>) and the signed-in split view (?currentJobId=<id>).
 * Selectors cover both layouts as of late 2026; LinkedIn changes markup often, so every field
 * falls back to JSON-LD and the generic parser.
 */
export const linkedin: JobParser = {
  name: 'linkedin',
  matches: (url) => /(^|\.)linkedin\.com$/.test(url.hostname) && url.pathname.startsWith('/jobs'),
  parse(doc, url) {
    const id = url.searchParams.get('currentJobId') ?? url.pathname.match(/\/jobs\/view\/(?:[^/]*-)?(\d+)/)?.[1]
    const description = doc.querySelector('.show-more-less-html__markup, #job-details, .jobs-description__content')
    return {
      url: id ? `https://www.linkedin.com/jobs/view/${id}/` : undefined,
      title: textOf(doc, [
        '.job-details-jobs-unified-top-card__job-title h1',
        '.jobs-unified-top-card__job-title',
        '.top-card-layout__title',
        'h1',
      ]),
      companyName: textOf(doc, [
        '.job-details-jobs-unified-top-card__company-name a',
        '.job-details-jobs-unified-top-card__company-name',
        '.topcard__org-name-link',
        '.top-card-layout__second-subline a',
      ]),
      location: textOf(doc, [
        '.job-details-jobs-unified-top-card__primary-description-container .tvm__text',
        '.topcard__flavor--bullet',
      ]),
      description: description ? elementToText(description) : undefined,
      source: 'LINKEDIN',
    }
  },
}
