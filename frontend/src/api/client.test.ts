import { afterEach, describe, expect, it, vi } from 'vitest'
import { useAuthStore } from '@/features/auth/store'
import { api, ApiError } from './client'

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

afterEach(() => {
  vi.unstubAllGlobals()
  useAuthStore.getState().clear()
})

describe('api', () => {
  it('sends the access token', async () => {
    useAuthStore.setState({ accessToken: 'a1', refreshToken: 'r1' })
    const fetchMock = vi.fn().mockResolvedValue(json(200, { ok: true }))
    vi.stubGlobal('fetch', fetchMock)

    await api('/me')

    expect(fetchMock.mock.calls[0]![1].headers.Authorization).toBe('Bearer a1')
  })

  it('refreshes once for parallel 401s and retries each request', async () => {
    useAuthStore.setState({ accessToken: 'old', refreshToken: 'r1' })
    const fetchMock = vi.fn(async (url: string, init: RequestInit) => {
      if (url.endsWith('/auth/refresh')) {
        return json(200, { accessToken: 'new', refreshToken: 'r2', tokenType: 'Bearer', expiresIn: 900 })
      }
      const auth = (init.headers as Record<string, string>).Authorization
      return auth === 'Bearer new' ? json(200, { ok: true }) : json(401, { title: 'Unauthorized' })
    })
    vi.stubGlobal('fetch', fetchMock)

    await Promise.all([api('/me'), api('/me')])

    const refreshCalls = fetchMock.mock.calls.filter(([url]) => url.endsWith('/auth/refresh'))
    expect(refreshCalls).toHaveLength(1)
    expect(useAuthStore.getState().refreshToken).toBe('r2')
  })

  it('signs out when refresh fails', async () => {
    useAuthStore.setState({ accessToken: 'old', refreshToken: 'r1' })
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json(401, { detail: 'Invalid refresh token' })))

    await expect(api('/me')).rejects.toBeInstanceOf(ApiError)
    expect(useAuthStore.getState().refreshToken).toBeNull()
  })

  it('exposes problem details', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json(409, { title: 'Conflict', detail: 'Taken' })))
    const err = await api('/auth/register', { method: 'POST', body: {}, auth: false }).catch((e: unknown) => e)
    expect(err).toBeInstanceOf(ApiError)
    expect((err as ApiError).status).toBe(409)
    expect((err as ApiError).message).toBe('Taken')
  })
})
