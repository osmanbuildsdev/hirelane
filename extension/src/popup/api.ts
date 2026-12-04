import type { CapturedJob } from '../content/types'

type Session = { server: string; email: string; accessToken: string; refreshToken: string }
type Tokens = { accessToken: string; refreshToken: string }

export type CaptureResult = { created: boolean; application: { id: string; title: string; company: { name: string } } }

export class ApiError extends Error {
  readonly status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

const KEY = 'hirelane.session'

export async function loadSession(): Promise<Session | null> {
  const data = await chrome.storage.local.get(KEY)
  return (data[KEY] as Session | undefined) ?? null
}

async function saveSession(s: Session) {
  await chrome.storage.local.set({ [KEY]: s })
}

export async function clearSession() {
  const s = await loadSession()
  await chrome.storage.local.remove(KEY)
  if (s) {
    // Best effort: revoke the refresh token on the server.
    await fetch(`${s.server}/api/v1/auth/logout`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: s.refreshToken }),
    }).catch(() => undefined)
  }
}

/** "localhost:3000" → "http://localhost:3000", no trailing slash. */
export function normalizeServer(input: string): string {
  let s = input.trim().replace(/\/+$/, '')
  if (!/^https?:\/\//i.test(s)) s = `${/^(localhost|127\.|192\.168\.|10\.)/.test(s) ? 'http' : 'https'}://${s}`
  return new URL(s).origin
}

async function problem(res: Response): Promise<ApiError> {
  try {
    const body = (await res.json()) as { detail?: string; title?: string }
    return new ApiError(res.status, body.detail ?? body.title ?? `HTTP ${res.status}`)
  } catch {
    return new ApiError(res.status, `HTTP ${res.status}`)
  }
}

const LAST = 'hirelane.last'

/** Server and email from the last sign-in, to prefill the form. */
export async function lastLogin(): Promise<{ server: string; email: string } | null> {
  const data = await chrome.storage.local.get(LAST)
  return (data[LAST] as { server: string; email: string } | undefined) ?? null
}

/**
 * Signs in. No host permission is needed: the API allows the extension origin through CORS.
 * (Requesting one opened a prompt that closed the popup mid sign-in.)
 */
export async function signIn(serverInput: string, email: string, password: string): Promise<Session> {
  const server = normalizeServer(serverInput)
  await chrome.storage.local.set({ [LAST]: { server, email } })
  const res = await fetch(`${server}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })
  if (!res.ok) throw await problem(res)
  const tokens = (await res.json()) as Tokens
  const session = { server, email, ...tokens }
  await saveSession(session)
  return session
}

async function refresh(s: Session): Promise<Session | null> {
  const res = await fetch(`${s.server}/api/v1/auth/refresh`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken: s.refreshToken }),
  })
  if (!res.ok) return null
  const next = { ...s, ...((await res.json()) as Tokens) }
  await saveSession(next)
  return next
}

export async function capture(job: CapturedJob): Promise<CaptureResult> {
  let session = await loadSession()
  if (!session) throw new ApiError(401, 'signed out')
  const send = (s: Session) =>
    fetch(`${s.server}/api/v1/capture`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${s.accessToken}` },
      body: JSON.stringify(job),
    })
  let res = await send(session)
  if (res.status === 401) {
    session = await refresh(session)
    if (!session) {
      await chrome.storage.local.remove(KEY)
      throw new ApiError(401, 'signed out')
    }
    res = await send(session)
  }
  if (!res.ok) throw await problem(res)
  return (await res.json()) as CaptureResult
}
