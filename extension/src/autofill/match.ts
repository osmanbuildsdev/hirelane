import type { FormField, Profile } from './types'

/**
 * Decides, for each form field, whether it is filled straight from the profile, sent to the AI
 * as an open question, or left alone. Pure functions, so the rules are easy to test and extend.
 */

export type Plan =
  | { action: 'profile'; value: string }
  | { action: 'resume' }
  | { action: 'ai' }
  | { action: 'skip'; reason: 'filled' | 'sensitive' | 'personal' | 'unknown' | 'empty' }

/** Lowercase, Turkish dotted/dotless i folded, accents removed: "Doğum Tarihi" → "dogum tarihi". */
export function norm(s: string): string {
  return s
    .replace(/İ/g, 'i')
    .toLowerCase()
    .replace(/ı/g, 'i')
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .replace(/[*:]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

/**
 * Questions HirePerch never answers for the user: equal-opportunity surveys and consent. Answering
 * them is the person's own choice.
 */
const SENSITIVE =
  /\b(gender|sex|cinsiyet\w*|race|racial|ethnic\w*|etnik\w*|veteran|disab\w*|engelli\w*|engel durumu\w*|pronoun\w*|hispanic|latino|sexual orientation|religio\w*|dini|dininiz|inanc\w*|consent|i agree|kvkk|gdpr|privacy|gizlilik|terms (and|&) conditions|terms of (service|use)|onayliyorum|acik riza)\b/

/**
 * Questions only the user can answer truthfully: how they heard about the job, and legal
 * statements about work authorization, visas and sponsorship. Neither the profile nor the AI
 * answers them. Matched on normalized text (no accents).
 */
const PERSONAL =
  /hear(d)? about|how did you (find|learn|come across)|who referred|referr(al|ed)|nereden (duy|ogren)|nasil (duy|ogren)|referans|authori[sz]ed to work|work authori[sz]ation|sponsor|\bvisas?\b|work permit|right to work|calisma izni|\bvize/

type Key =
  | 'fullName'
  | 'firstName'
  | 'lastName'
  | 'email'
  | 'phone'
  | 'linkedinUrl'
  | 'githubUrl'
  | 'portfolioUrl'
  | 'location'
  | 'city'
  | 'country'
  | 'postalCode'
  | 'address'
  | 'birthDate'
  | 'currentCompany'
  | 'currentTitle'
  | 'yearsOfExperience'
  | 'salaryExpectation'
  | 'noticePeriod'
  | 'willingToRelocate'
  | 'militaryStatus'

const AUTOCOMPLETE: Record<string, Key> = {
  name: 'fullName',
  'given-name': 'firstName',
  'family-name': 'lastName',
  email: 'email',
  tel: 'phone',
  'tel-national': 'phone',
  'street-address': 'address',
  'address-line1': 'address',
  'address-level2': 'city',
  country: 'country',
  'country-name': 'country',
  'postal-code': 'postalCode',
  bday: 'birthDate',
  organization: 'currentCompany',
  'organization-title': 'currentTitle',
}

/**
 * Checked in order, first match wins, against the normalized label and then the hints. Order
 * matters: "email address" must hit email before address, "ad soyad" full name before last name.
 * `question: true` rules also apply to long, question-like labels.
 */
const RULES: { key: Key; label: RegExp; hints?: RegExp; question?: boolean }[] = [
  { key: 'email', label: /e-?mail|e-?posta|eposta/, hints: /e-?mail/ },
  { key: 'fullName', label: /full ?name|^name$|^your name$|ad ?soyad|adi ?soyadi|isim ?soyisim/, hints: /full_?name|^name$/ },
  { key: 'firstName', label: /first ?name|given name|^ad$|^adi(niz)?$|^isim$|^isminiz$/, hints: /first_?name|fname|given_?name/ },
  { key: 'lastName', label: /last ?name|surname|family name|soyad|soyisim/, hints: /last_?name|lname|surname|family_?name/ },
  { key: 'phone', label: /phone|mobile|telefon|cep|gsm/, hints: /phone|mobile|tel\b/ },
  { key: 'linkedinUrl', label: /linkedin/, hints: /linkedin/ },
  { key: 'githubUrl', label: /github/, hints: /github/ },
  { key: 'portfolioUrl', label: /portfolio|website|web site|personal site|kisisel (web|site)/, hints: /portfolio|website/ },
  { key: 'birthDate', label: /birth|dogum/, hints: /birth|bday|dob\b/ },
  { key: 'postalCode', label: /zip|postal|posta kodu/, hints: /zip|postal/ },
  { key: 'location', label: /^location$|^konum$|current location|where are you (based|located)|nerede yasiyorsun/ },
  { key: 'city', label: /\bcity\b|sehir|^il$|town/, hints: /\bcity\b/ },
  { key: 'country', label: /country|ulke/, hints: /country/ },
  { key: 'address', label: /address|adres/, hints: /address/ },
  { key: 'currentCompany', label: /current (company|employer)|^company$|^employer$|mevcut (sirket|isyeri)|calistig\w* (sirket|kurum)/ },
  { key: 'currentTitle', label: /current (title|position|role)|^job title$|^title$|unvan/ },
  { key: 'yearsOfExperience', label: /years of (professional )?experience|how many years|kac yil|deneyim (suresi|yili)|yil(lik)? deneyim/, question: true },
  { key: 'salaryExpectation', label: /salary|compensation|pay expectation|maas|ucret beklenti/, question: true },
  { key: 'noticePeriod', label: /notice period|ihbar|available to start|start date|when can you start|baslayabilir/, question: true },
  { key: 'willingToRelocate', label: /relocat|tasin/, question: true },
  { key: 'militaryStatus', label: /askerlik|military/, question: true },
]

const YES = /^(yes|evet|y|true|1)\b/
const NO = /^(no|hayir|n|false|0)\b/

function looksLikeQuestion(label: string) {
  return label.includes('?') || label.length > 60
}

function profileValue(key: Key, p: Profile): string | null {
  const join = (...parts: (string | null)[]) => parts.filter(Boolean).join(', ') || null
  switch (key) {
    case 'fullName':
      return [p.firstName, p.lastName].filter(Boolean).join(' ') || null
    case 'location':
      return join(p.city, p.country)
    case 'yearsOfExperience':
      return p.yearsOfExperience == null ? null : String(p.yearsOfExperience)
    case 'willingToRelocate':
      return p.willingToRelocate == null ? null : p.willingToRelocate ? 'yes' : 'no'
    default:
      return p[key]
  }
}

/** The option that means the same as `value`, compared loosely; yes/no understood in TR and EN. */
export function pickOption(options: string[], value: string): string | null {
  const want = norm(value)
  if (!want) return null
  const exact = options.find((o) => norm(o) === want)
  if (exact) return exact
  if (want === 'yes' || want === 'no') {
    const rx = want === 'yes' ? YES : NO
    return options.find((o) => rx.test(norm(o))) ?? null
  }
  const starts = options.filter((o) => norm(o).startsWith(want) || want.startsWith(norm(o)))
  return starts.length === 1 ? starts[0]! : null
}

function keyFor(field: FormField): Key | null {
  const ac = field.autocomplete.split(/\s+/).pop() ?? ''
  if (AUTOCOMPLETE[ac]) return AUTOCOMPLETE[ac]
  const label = norm(field.label)
  const hints = norm(field.hints)
  const question = looksLikeQuestion(field.label)
  for (const rule of RULES) {
    if (question && !rule.question) continue
    if (rule.label.test(label) || (!label && rule.hints?.test(hints)) || (rule.hints?.test(hints) && !question)) {
      return rule.key
    }
  }
  return null
}

export function planField(field: FormField, profile: Profile): Plan {
  if (field.filled) return { action: 'skip', reason: 'filled' }
  const text = norm(`${field.label} ${field.hints}`)
  if (SENSITIVE.test(text)) return { action: 'skip', reason: 'sensitive' }
  if (PERSONAL.test(norm(field.label))) return { action: 'skip', reason: 'personal' }

  if (field.kind === 'file') {
    if (/resume|\bcv\b|ozgecmis|curriculum/.test(text) && !/cover/.test(text)) return { action: 'resume' }
    return { action: 'skip', reason: 'unknown' }
  }

  const key = keyFor(field)
  if (key) {
    const value = profileValue(key, profile)
    if (value != null && value !== '') {
      if (field.options) {
        const option = pickOption(field.options, value)
        if (option) return { action: 'profile', value: option }
        // a known topic but no matching choice: let the AI read the options
        return field.label ? { action: 'ai' } : { action: 'skip', reason: 'empty' }
      }
      if (key === 'willingToRelocate') return field.label ? { action: 'ai' } : { action: 'skip', reason: 'empty' }
      const max = field.maxLength
      return { action: 'profile', value: max && value.length > max ? value.slice(0, max) : value }
    }
    // the profile has no value for this: a question-like field can still go to the AI
    if (!looksLikeQuestion(field.label) && !field.options) return { action: 'skip', reason: 'empty' }
  }

  if (!field.label) return { action: 'skip', reason: 'unknown' }
  if (field.kind === 'textarea') return { action: 'ai' }
  if (field.options && field.options.length > 0) return { action: 'ai' }
  if (field.kind === 'text' && looksLikeQuestion(field.label)) return { action: 'ai' }
  return { action: 'skip', reason: 'unknown' }
}
