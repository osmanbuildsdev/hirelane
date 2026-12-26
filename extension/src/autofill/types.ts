/** The user's profile as GET /api/v1/profile returns it. Every field may be null. */
export type Profile = {
  firstName: string | null
  lastName: string | null
  email: string | null
  phone: string | null
  address: string | null
  city: string | null
  country: string | null
  postalCode: string | null
  birthDate: string | null
  linkedinUrl: string | null
  githubUrl: string | null
  portfolioUrl: string | null
  currentTitle: string | null
  currentCompany: string | null
  yearsOfExperience: number | null
  salaryExpectation: string | null
  noticePeriod: string | null
  willingToRelocate: boolean | null
  workAuthorization: string | null
  militaryStatus: string | null
  summary: string | null
  experience: unknown[]
  education: unknown[]
  /** 'en' or 'tr' forces the language of AI answers; null follows each question. */
  answerLanguage: 'en' | 'tr' | null
}

export type FieldKind = 'text' | 'email' | 'tel' | 'url' | 'number' | 'date' | 'textarea' | 'select' | 'radio' | 'file'

/** One fillable control on the page (a radio group counts as one), as the scanner saw it. */
export type FormField = {
  /** Stable within the page: stored on the element as data-hireperch-id. */
  id: string
  kind: FieldKind
  /** The question a person reads next to the control. */
  label: string
  /** name, id, placeholder and autocomplete, for matching when the label is vague. */
  hints: string
  autocomplete: string
  required: boolean
  maxLength?: number
  /** Visible choices of a select or radio group. */
  options?: string[]
  /** Already has a value: never overwritten. */
  filled: boolean
}

export type FillSource = 'profile' | 'ai'

export type FillOp = {
  id: string
  value?: string
  /** A file to attach, e.g. the résumé PDF. */
  file?: { name: string; type: string; base64: string }
  source: FillSource
  /** AI answers marked low need the user's eyes most. */
  low?: boolean
}

export type ScanResult = {
  fields: FormField[]
  /** The posting, when the form is on the same page as the job (Greenhouse, Lever, ...). */
  job: { url: string; title: string; companyName: string; description: string }
}
