export type Source = 'LINKEDIN' | 'KARIYER_NET' | 'TECHCAREER' | 'YOUTHALL' | 'INDEED' | 'COMPANY_SITE' | 'OTHER'
export type WorkMode = 'REMOTE' | 'HYBRID' | 'ONSITE'

/** What the extension sends to POST /api/v1/capture after the user reviews it. */
export type CapturedJob = {
  url: string
  title: string
  companyName: string
  location: string
  description: string
  workMode?: WorkMode
  salaryMin?: number
  salaryMax?: number
  currency?: string
  source?: Source
}

/** One parser per site. New sites are a good first contribution: see CONTRIBUTING.md. */
export interface JobParser {
  name: string
  matches(url: URL): boolean
  parse(doc: Document, url: URL): Partial<CapturedJob>
}
