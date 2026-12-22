import { describe, expect, it } from 'vitest'
import { extractJob } from './extract'
import { htmlToText } from './text'

const page = (html: string) => new DOMParser().parseFromString(html, 'text/html')

const jsonLd = (data: unknown) => `<script type="application/ld+json">${JSON.stringify(data)}</script>`

describe('JSON-LD JobPosting', () => {
  it('reads title, company, location, salary and remote flag', () => {
    const doc = page(
      jsonLd({
        '@context': 'https://schema.org',
        '@graph': [
          { '@type': 'Organization', name: 'Not this one' },
          {
            '@type': 'JobPosting',
            title: 'Backend Engineer',
            hiringOrganization: { '@type': 'Organization', name: 'Kestrel Pay' },
            jobLocation: { '@type': 'Place', address: { addressLocality: 'Istanbul', addressCountry: 'TR' } },
            jobLocationType: 'TELECOMMUTE',
            description: '&lt;p&gt;We build payments.&lt;/p&gt;<ul><li>Java 21</li><li>Spring Boot</li></ul>',
            baseSalary: { '@type': 'MonetaryAmount', currency: 'try', value: { minValue: 85000, maxValue: '110000' } },
          },
        ],
      }),
    )
    const job = extractJob(doc, 'https://careers.kestrel.example/jobs/42?utm_source=x')
    expect(job).toMatchObject({
      title: 'Backend Engineer',
      companyName: 'Kestrel Pay',
      location: 'Istanbul, TR',
      workMode: 'REMOTE',
      salaryMin: 85000,
      salaryMax: 110000,
      currency: 'TRY',
      url: 'https://careers.kestrel.example/jobs/42?utm_source=x',
    })
    expect(job.description).toContain('• Java 21')
    expect(job.description).toContain('• Spring Boot')
  })

  it('ignores malformed blocks and keeps looking', () => {
    const doc = page(`<script type="application/ld+json">{not json</script>${jsonLd([{ '@type': ['JobPosting'], title: 'Data Engineer', hiringOrganization: 'Atlas' }])}`)
    expect(extractJob(doc, 'https://x.example/j')).toMatchObject({ title: 'Data Engineer', companyName: 'Atlas' })
  })
})

describe('LinkedIn', () => {
  it('builds the canonical job URL from the split view and reads the top card', () => {
    const doc = page(`
      <div class="job-details-jobs-unified-top-card__job-title"><h1> Software Engineer II </h1></div>
      <div class="job-details-jobs-unified-top-card__company-name"><a href="/company/northwind">Northwind Labs</a></div>
      <div class="job-details-jobs-unified-top-card__primary-description-container"><span class="tvm__text">Istanbul, Türkiye</span></div>
      <div id="job-details"><p>About the role</p><ul><li>Kotlin</li></ul></div>`)
    const job = extractJob(doc, 'https://www.linkedin.com/jobs/collections/recommended/?currentJobId=4012345&trk=x')
    expect(job).toMatchObject({
      url: 'https://www.linkedin.com/jobs/view/4012345/',
      title: 'Software Engineer II',
      companyName: 'Northwind Labs',
      location: 'Istanbul, Türkiye',
      source: 'LINKEDIN',
    })
    expect(job.description).toContain('• Kotlin')
  })

  it('prefers JSON-LD fields but keeps the LinkedIn job URL', () => {
    const doc = page(`${jsonLd({ '@type': 'JobPosting', title: 'From JSON-LD', hiringOrganization: { name: 'Acme' }, url: 'https://www.linkedin.com/jobs/view/backend-at-acme-777?trk=abc' })}<h1>From DOM</h1>`)
    const job = extractJob(doc, 'https://www.linkedin.com/jobs/view/backend-at-acme-777/')
    expect(job.title).toBe('From JSON-LD')
    expect(job.url).toBe('https://www.linkedin.com/jobs/view/777/')
  })
})

describe('LinkedIn without known class names', () => {
  it('falls back to the tab title, the /company/ link and #job-details', () => {
    const doc = page(`
      <head><title>(3) Backend Engineer | Kestrel Pay | LinkedIn</title></head>
      <body><main>
        <div class="x1a2b3"><a href="/company/kestrel-pay/life/">Kestrel Pay</a></div>
        <div id="job-details"><span>We build payments with Java.</span></div>
      </main></body>`)
    const job = extractJob(doc, 'https://www.linkedin.com/jobs/search/?currentJobId=555&keywords=java')
    expect(job).toMatchObject({
      url: 'https://www.linkedin.com/jobs/view/555/',
      title: 'Backend Engineer',
      companyName: 'Kestrel Pay',
      description: 'We build payments with Java.',
    })
  })

  it('saves the posting the pane shows when the address bar has already moved on', () => {
    // Clicked another job in the list; the address changed, the pane has not loaded yet.
    const doc = page(`
      <div class="job-details-jobs-unified-top-card__job-title">
        <h1><a href="/jobs/view/4496672100/?trk=x">Senior Software Engineer, Fullstack</a></h1>
      </div>
      <div class="job-details-jobs-unified-top-card__company-name"><a href="/company/affirm">Affirm</a></div>
      <div id="job-details"><p>At Affirm, we exist for the moments that matter.</p></div>`)
    const job = extractJob(doc, 'https://www.linkedin.com/jobs/search/?currentJobId=4459580851&keywords=ledger')
    expect(job).toMatchObject({
      url: 'https://www.linkedin.com/jobs/view/4496672100/',
      title: 'Senior Software Engineer, Fullstack',
      companyName: 'Affirm',
    })
  })

  it('reads nothing from a search page with no posting open', () => {
    const doc = page(`
      <head>
        <title>11.000+ Software Engineer, Remote Jobs in Birleşik Devletler | LinkedIn</title>
        <meta name="description" content="Today's top 11,000+ Software Engineer, Remote jobs in Birleşik Devletler.">
        <meta property="og:title" content="11.000+ Software Engineer, Remote Jobs in Birleşik Devletler">
      </head>
      <body><main><h1>11.000+ Software Engineer, Remote Jobs in Birleşik Devletler</h1>
        <div><a href="/company/affirm">Affirm</a></div></main></body>`)
    const job = extractJob(doc, 'https://www.linkedin.com/jobs/search/?keywords=software%20engineer&currentJobId=4457343355')
    expect(job).toMatchObject({ title: '', companyName: '', description: '', source: 'LINKEDIN' })
  })

  it('still reads a bare <h1> on a posting page', () => {
    const doc = page('<main><h1>Platform Engineer</h1><div><a href="/company/atlas">Atlas</a></div></main>')
    expect(extractJob(doc, 'https://www.linkedin.com/jobs/view/123/')).toMatchObject({ title: 'Platform Engineer', companyName: 'Atlas' })
  })

  it('ignores search-page tab titles', async () => {
    const { fromTabTitle } = await import('./parsers/linkedin')
    expect(fromTabTitle('Java jobs in Istanbul | LinkedIn')).toEqual({})
    expect(fromTabTitle('(12+) Data Engineer | Atlas | LinkedIn')).toEqual({ title: 'Data Engineer', companyName: 'Atlas' })
  })
})

describe('Kariyer.net', () => {
  it('fills gaps from the page when JSON-LD is missing', () => {
    const doc = page(`
      <h1 class="job-title">Java Developer</h1>
      <div class="company-name"><a>Tandem Bank</a></div>
      <div class="job-location">İstanbul (Avr.)</div>
      <div class="job-detail-content"><p>Spring Boot, PostgreSQL</p></div>`)
    expect(extractJob(doc, 'https://www.kariyer.net/is-ilani/tandem-bank-java-developer-1842')).toMatchObject({
      title: 'Java Developer',
      companyName: 'Tandem Bank',
      location: 'İstanbul (Avr.)',
      description: 'Spring Boot, PostgreSQL',
      source: 'KARIYER_NET',
    })
  })
})

describe('generic fallback', () => {
  it('uses Open Graph, the canonical link and the user selection', () => {
    const doc = page(`
      <head><title>Platform Engineer | Fennel Careers</title>
      <meta property="og:site_name" content="Fennel">
      <link rel="canonical" href="https://fennel.example/careers/platform-engineer"></head>`)
    expect(extractJob(doc, 'https://fennel.example/careers/platform-engineer?ref=hn', '  We run Kubernetes.  ')).toMatchObject({
      title: 'Platform Engineer',
      companyName: 'Fennel',
      url: 'https://fennel.example/careers/platform-engineer',
      description: 'We run Kubernetes.',
    })
  })
})

describe('htmlToText', () => {
  it('drops scripts and keeps structure', () => {
    expect(htmlToText('<p>One</p><script>alert(1)</script><p>Two&nbsp;words</p>')).toBe('One\n\nTwo words')
  })
})
