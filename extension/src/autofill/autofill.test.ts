import { describe, expect, it } from 'vitest'
import { applyFills, showBanner } from './fill'
import { norm, pickOption, planField } from './match'
import { scanForm } from './scan'
import type { FormField, Profile } from './types'

const profile: Profile = {
  firstName: 'Ada',
  lastName: 'Lovelace',
  email: 'ada@example.com',
  phone: '+90 555 000 00 00',
  address: 'Moda Cd. 1',
  city: 'İstanbul',
  country: 'Türkiye',
  postalCode: '34710',
  birthDate: null,
  linkedinUrl: 'https://linkedin.com/in/ada',
  githubUrl: null,
  portfolioUrl: null,
  currentTitle: 'Backend Developer',
  currentCompany: 'Acme',
  yearsOfExperience: 4,
  salaryExpectation: null,
  noticePeriod: '1 month',
  willingToRelocate: true,
  workAuthorization: null,
  militaryStatus: null,
  summary: null,
  experience: [],
  education: [],
  answerLanguage: null,
}

const page = (html: string) => {
  document.body.innerHTML = html
  return document
}

const field = (over: Partial<FormField>): FormField => ({
  id: 'x',
  kind: 'text',
  label: '',
  hints: '',
  autocomplete: '',
  required: false,
  filled: false,
  ...over,
})

describe('norm', () => {
  it('folds Turkish letters and punctuation', () => {
    expect(norm('Doğum Tarihi *')).toBe('dogum tarihi')
    expect(norm('ŞEHİR:')).toBe('sehir')
  })
})

describe('planField', () => {
  it('fills contact fields from the profile, in Turkish and English', () => {
    expect(planField(field({ label: 'First name' }), profile)).toEqual({ action: 'profile', value: 'Ada' })
    expect(planField(field({ label: 'Soyadınız' }), profile)).toEqual({ action: 'profile', value: 'Lovelace' })
    expect(planField(field({ label: 'Ad Soyad' }), profile)).toEqual({ action: 'profile', value: 'Ada Lovelace' })
    expect(planField(field({ label: 'Email address', kind: 'email' }), profile)).toEqual({ action: 'profile', value: 'ada@example.com' })
    expect(planField(field({ label: 'Cep telefonu' }), profile)).toEqual({ action: 'profile', value: '+90 555 000 00 00' })
    expect(planField(field({ label: 'LinkedIn Profile' }), profile)).toEqual({ action: 'profile', value: 'https://linkedin.com/in/ada' })
    expect(planField(field({ label: 'Location' }), profile)).toEqual({ action: 'profile', value: 'İstanbul, Türkiye' })
  })

  it('trusts autocomplete over a vague label', () => {
    expect(planField(field({ label: 'Field 3', autocomplete: 'section-a family-name' }), profile)).toEqual({ action: 'profile', value: 'Lovelace' })
  })

  it('uses name and id hints when there is no label', () => {
    expect(planField(field({ hints: 'job_application[first_name]' }), profile)).toEqual({ action: 'profile', value: 'Ada' })
  })

  it('sends open questions to the AI', () => {
    expect(planField(field({ label: 'Why do you want to work at Acme?', kind: 'textarea' }), profile)).toEqual({ action: 'ai' })
    expect(planField(field({ label: 'Cover letter', kind: 'textarea' }), profile)).toEqual({ action: 'ai' })
    expect(planField(field({ label: 'What is your expected salary?' }), profile)).toEqual({ action: 'ai' })
    expect(planField(field({ label: 'In 2-3 sentences, describe a specific project from your resume.', kind: 'textarea' }), profile)).toEqual({ action: 'ai' })
    expect(planField(field({ label: "Anything else you'd like us to know?", kind: 'textarea' }), profile)).toEqual({ action: 'ai' })
  })

  it('maps yes/no profile answers onto the offered choices', () => {
    const f = field({ label: 'Are you willing to relocate?', kind: 'select', options: ['Evet', 'Hayır'] })
    expect(planField(f, profile)).toEqual({ action: 'profile', value: 'Evet' })
  })

  it('never answers equal-opportunity or consent questions', () => {
    expect(planField(field({ label: 'Gender', options: ['Female', 'Male'] }), profile).action).toBe('skip')
    expect(planField(field({ label: 'Engellilik durumunuz', options: ['Var', 'Yok'] }), profile).action).toBe('skip')
    expect(planField(field({ label: 'KVKK aydınlatma metni', options: ['Okudum'] }), profile).action).toBe('skip')
    // ...but ordinary words that merely look similar are fine
    expect(planField(field({ label: 'Dinamik bir ekipte neden çalışmak istiyorsunuz?', kind: 'textarea' }), profile)).toEqual({ action: 'ai' })
  })

  it('leaves source and legal questions to the user', () => {
    const personal = { action: 'skip', reason: 'personal' }
    expect(planField(field({ label: 'How did you hear about Realm?' }), profile)).toEqual(personal)
    expect(planField(field({ label: 'Bu ilanı nereden duydunuz?' }), profile)).toEqual(personal)
    expect(planField(field({ label: 'Are you legally authorized to work in United States without sponsorship?', kind: 'radio', options: ['Yes', 'No'] }), profile)).toEqual(personal)
    expect(planField(field({ label: 'Do you now or in the future require sponsorship for employment visa status?', kind: 'radio', options: ['No', 'Yes'] }), profile)).toEqual(personal)
    expect(planField(field({ label: 'Çalışma izniniz var mı?', options: ['Evet', 'Hayır'] }), profile)).toEqual(personal)
    expect(planField(field({ label: 'Do you hold a valid visa?', options: ['Yes', 'No'] }), profile)).toEqual(personal)
    expect(planField(field({ label: 'Vize durumunuz nedir?' }), profile)).toEqual(personal)
  })

  it('leaves filled fields and unknown ones alone', () => {
    expect(planField(field({ label: 'First name', filled: true }), profile).action).toBe('skip')
    expect(planField(field({ label: 'Referral code' }), profile).action).toBe('skip')
    expect(planField(field({ label: 'GitHub' }), profile)).toEqual({ action: 'skip', reason: 'empty' })
  })

  it('attaches the résumé but not a cover letter file', () => {
    expect(planField(field({ label: 'Resume/CV', kind: 'file' }), profile)).toEqual({ action: 'resume' })
    expect(planField(field({ label: 'Özgeçmiş yükle', kind: 'file' }), profile)).toEqual({ action: 'resume' })
    expect(planField(field({ label: 'Cover letter', kind: 'file' }), profile).action).toBe('skip')
  })
})

describe('pickOption', () => {
  it('matches loosely and understands yes/no', () => {
    expect(pickOption(['Turkey', 'Türkiye', 'Germany'], 'türkiye')).toBe('Türkiye')
    expect(pickOption(['Yes, I am', 'No'], 'yes')).toBe('Yes, I am')
    expect(pickOption(['A', 'B'], 'C')).toBeNull()
  })
})

describe('scanForm', () => {
  it('reads labels from <label>, aria and nearby text, and groups radios', () => {
    const doc = page(`
      <form>
        <label for="fn">First Name <span>*</span></label><input id="fn" name="first_name" required>
        <input aria-label="Email" type="email" value="x@y.z">
        <div><span class="field-label">Why us?</span><textarea maxlength="500"></textarea></div>
        <select name="country"><option value="">Select…</option><option value="tr">Türkiye</option></select>
        <fieldset><legend>Will you relocate?</legend>
          <label><input type="radio" name="rel" value="y"> Yes</label>
          <label><input type="radio" name="rel" value="n"> No</label>
        </fieldset>
        <input type="password" name="pw"><input type="hidden" name="token"><input type="checkbox" name="agree">
        <div style="display:none"><input name="trap"></div>
        <input type="file" name="resume" style="display:none">
      </form>`)
    const fields = scanForm(doc)
    expect(fields.map((f) => [f.kind, f.label, f.filled])).toEqual([
      ['text', 'First Name', false],
      ['email', 'Email', true],
      ['textarea', 'Why us?', false],
      ['select', '', false],
      ['radio', 'Will you relocate?', false],
      ['file', '', false],
    ])
    expect(fields[0]!.required).toBe(true)
    expect(fields[2]!.maxLength).toBe(500)
    expect(fields[3]!.options).toEqual(['Türkiye'])
    expect(fields[3]!.hints).toBe('country')
    expect(fields[4]!.options).toEqual(['Yes', 'No'])
  })

  it('keeps ids stable across scans', () => {
    const doc = page('<input name="a">')
    expect(scanForm(doc)[0]!.id).toBe(scanForm(doc)[0]!.id)
  })
})

describe('applyFills', () => {
  it('fills text, select and radio, fires events, and never overwrites', () => {
    const doc = page(`
      <input name="first"><input name="last" value="typed">
      <select name="c"><option value="">-</option><option value="tr">Türkiye</option></select>
      <label><input type="radio" name="r" value="1"> Evet</label><label><input type="radio" name="r" value="0"> Hayır</label>`)
    const [first, last, select, radio] = scanForm(doc)
    const events: string[] = []
    doc.querySelector('input[name="first"]')!.addEventListener('input', () => events.push('input'))
    doc.querySelector('input[name="first"]')!.addEventListener('change', () => events.push('change'))

    const n = applyFills(doc, [
      { id: first!.id, value: 'Ada', source: 'profile' },
      { id: last!.id, value: 'Lovelace', source: 'profile' },
      { id: select!.id, value: 'türkiye', source: 'profile' },
      { id: radio!.id, value: 'Hayır', source: 'ai' },
      { id: 'missing', value: 'x', source: 'ai' },
    ])

    expect(n).toBe(3)
    expect(doc.querySelector<HTMLInputElement>('input[name="first"]')!.value).toBe('Ada')
    expect(doc.querySelector<HTMLInputElement>('input[name="last"]')!.value).toBe('typed')
    expect(doc.querySelector<HTMLSelectElement>('select')!.value).toBe('tr')
    expect(doc.querySelector<HTMLInputElement>('input[value="0"]')!.checked).toBe(true)
    expect(events).toEqual(['input', 'change'])
    expect(doc.querySelector('input[name="first"]')!.getAttribute('data-hireperch-filled')).toBe('profile')
  })

  it('shows one banner and never scans it', () => {
    const doc = page('<input name="a">')
    showBanner(doc, 'one')
    showBanner(doc, 'two', 'ok')
    expect(doc.querySelectorAll('#hireperch-banner')).toHaveLength(1)
    expect(doc.getElementById('hireperch-banner')!.shadowRoot!.querySelector('p')!.textContent).toBe('two')
    expect(scanForm(doc)).toHaveLength(1)
  })
})

describe('showBanner auto-hide', () => {
  it('removes a timed notice and keeps an untimed one', async () => {
    const doc = page('<p>x</p>')
    showBanner(doc, 'saved', 'ok', 20)
    expect(doc.getElementById('hireperch-banner')).not.toBeNull()
    await new Promise((r) => setTimeout(r, 40))
    expect(doc.getElementById('hireperch-banner')).toBeNull()
    showBanner(doc, 'check the form', 'ok')
    await new Promise((r) => setTimeout(r, 40))
    expect(doc.getElementById('hireperch-banner')).not.toBeNull()
  })
})
