import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { Application } from '@/features/applications/types'
import { setLanguage } from '@/i18n'
import { MatchCard } from './MatchCard'

const app = (patch: Partial<Application> = {}): Application => ({
  id: 'a1',
  company: { id: 'c', name: 'Acme', website: null },
  title: 'Backend',
  jobUrl: null,
  source: null,
  status: 'APPLIED',
  boardPosition: 0,
  workMode: null,
  location: null,
  salaryMin: null,
  salaryMax: null,
  currency: null,
  description: 'Java, Spring Boot, Kafka',
  notes: null,
  resumeId: 'r1',
  appliedAt: null,
  lastActivityAt: '2026-12-01T00:00:00Z',
  createdAt: '2026-12-01T00:00:00Z',
  updatedAt: '2026-12-01T00:00:00Z',
  ...patch,
})

function mockApi(routes: Record<string, unknown>) {
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string) => {
      const path = url.replace('/api/v1', '')
      if (!(path in routes)) return new Response(null, { status: 404 })
      const body = routes[path]
      return body === null ? new Response(null, { status: 204 }) : Response.json(body)
    }),
  )
}

function renderCard(a: Application) {
  setLanguage('en')
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={qc}>
      <MemoryRouter>
        <MatchCard app={a} />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

const resumes = [{ id: 'r1', label: 'Backend CV v3', isDefault: true, hasText: true, usedIn: 1, repliedTo: 0, originalFilename: null, sizeBytes: 1, createdAt: '2026-12-01T00:00:00Z' }]

afterEach(() => vi.unstubAllGlobals())

describe('MatchCard', () => {
  it('renders nothing when AI is off', async () => {
    mockApi({ '/ai/status': { enabled: false, provider: 'none', model: null, local: false }, '/resumes': resumes })
    const { container } = renderCard(app())
    await new Promise((r) => setTimeout(r, 20))
    expect(container).toBeEmptyDOMElement()
  })

  it('asks for a description before matching', async () => {
    mockApi({ '/ai/status': { enabled: true, provider: 'ollama', model: 'llama3.1:8b', local: true }, '/resumes': resumes, '/applications/a1/match/latest': null })
    renderCard(app({ description: null }))
    expect(await screen.findByText(/Add the job description/)).toBeInTheDocument()
  })

  it('shows the latest score, keywords and where it ran', async () => {
    mockApi({
      '/ai/status': { enabled: true, provider: 'ollama', model: 'llama3.1:8b', local: true },
      '/resumes': resumes,
      '/applications/a1/match/latest': {
        id: 'm1', applicationId: 'a1', resumeId: 'r1', score: 82,
        matchedKeywords: ['Java'], missingKeywords: ['Kafka'], suggestions: ['Name the Kafka work.'],
        model: 'ollama:llama3.1:8b', cached: true, createdAt: '2026-12-02T10:00:00Z',
      },
    })
    renderCard(app())
    expect(await screen.findByRole('img', { name: 'Match score 82 out of 100' })).toBeInTheDocument()
    expect(screen.getByText('Strong fit')).toBeInTheDocument()
    expect(screen.getByText('Kafka')).toBeInTheDocument()
    expect(screen.getByText(/your data stayed on this machine/)).toBeInTheDocument()
  })
})
