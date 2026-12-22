import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { setLanguage } from '@/i18n'
import { ConnectExtension } from './ConnectExtension'

function renderIt() {
  const client = new QueryClient({ defaultOptions: { mutations: { retry: false } } })
  return render(
    <QueryClientProvider client={client}>
      <ConnectExtension />
    </QueryClientProvider>,
  )
}

describe('ConnectExtension', () => {
  beforeEach(() => setLanguage('en'))
  afterEach(() => vi.unstubAllGlobals())

  it('shows a fresh code with its time left', async () => {
    const expiresAt = new Date(Date.now() + 10 * 60_000).toISOString()
    const fetchMock = vi.fn(async () => Response.json({ code: '482913', expiresAt }, { status: 201 }))
    vi.stubGlobal('fetch', fetchMock)
    renderIt()

    await userEvent.click(screen.getByRole('button', { name: 'Connect the extension' }))

    expect(await screen.findByText('482 913')).toBeInTheDocument()
    expect(screen.getByRole('timer')).toHaveTextContent(/Expires in (10:00|9:5\d)/)
    expect(screen.getByRole('button', { name: 'New code' })).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/extension/pairing-codes', expect.objectContaining({ method: 'POST' }))
  })

  it('says when a code has expired', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => Response.json({ code: '111111', expiresAt: new Date(Date.now() - 1000).toISOString() })))
    renderIt()
    await userEvent.click(screen.getByRole('button', { name: 'Connect the extension' }))
    expect(await screen.findByText('The code expired. Create a new one.')).toBeInTheDocument()
    expect(screen.queryByText('111 111')).not.toBeInTheDocument()
  })
})
