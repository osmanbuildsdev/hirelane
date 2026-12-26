import type { Profile } from '../autofill/types'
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

const KEY = 'hireperch.session'
const OLD_KEY = 'hirelane.session'

/** Reads a value, first moving it from the key it had when the extension was called Hirelane. */
export async function readMoved<T>(oldKey: string, key: string): Promise<T | undefined> {
  const data = await chrome.storage.local.get([oldKey, key])
  const old = data[oldKey] as T | undefined
  const value = (data[key] as T | undefined) ?? old
  if (old !== undefined) {
    await chrome.storage.local.set({ [key]: value })
    await chrome.storage.local.remove(oldKey)
  }
  return value
}

export async function loadSession(): Promise<Session | null> {
  return (await readMoved<Session>(OLD_KEY, KEY)) ?? null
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

const LAST = 'hireperch.last'
const OLD_LAST = 'hirelane.last'

/** chrome.storage.session key: the application saved last, so a form on another site can use its posting. */
export const LAST_CAPTURE = 'hireperch.lastCapture'

/** Server and email from the last sign-in, to prefill the form. */
export async function lastLogin(): Promise<{ server: string; email: string } | null> {
  return (await readMoved<{ server: string; email: string }>(OLD_LAST, LAST)) ?? null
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

/** Signs in with a one-time code from HirePerch's settings page, so no password is typed here. */
export async function pairWithCode(serverInput: string, code: string): Promise<Session> {
  const server = normalizeServer(serverInput)
  const res = await fetch(`${server}/api/v1/extension/pair`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ code: code.trim() }),
  })
  if (!res.ok) throw await problem(res)
  const body = (await res.json()) as Tokens & { email: string }
  await chrome.storage.local.set({ [LAST]: { server, email: body.email } })
  const session = { server, email: body.email, accessToken: body.accessToken, refreshToken: body.refreshToken }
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

/** An authenticated API call. Refreshes the access token once on 401; signs out if that fails. */
async function authed(path: string, init: RequestInit = {}): Promise<Response> {
  let session = await loadSession()
  if (!session) throw new ApiError(401, 'signed out')
  const send = (s: Session) =>
    fetch(`${s.server}/api/v1${path}`, {
      ...init,
      headers: {
        ...(init.body ? { 'Content-Type': 'application/json' } : {}),
        Authorization: `Bearer ${s.accessToken}`,
      },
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
  return res
}

async function json<T>(path: string, init: RequestInit = {}): Promise<T> {
  return (await (await authed(path, init)).json()) as T
}

export const capture = (job: CapturedJob) =>
  json<CaptureResult>('/capture', { method: 'POST', body: JSON.stringify(job) })

export const fetchProfile = () => json<Profile>('/profile')

export const fetchAiStatus = () => json<{ enabled: boolean; local: boolean }>('/ai/status')

export type AutofillQuestion = { id: string; label: string; type: string; maxLength?: number; options?: string[] }
export type AutofillAnswer = { id: string; answer: string; confidence: 'high' | 'medium' | 'low' }

export const fetchAnswers = (body: {
  applicationId?: string
  job: { url: string; title: string; companyName: string; description: string }
  questions: AutofillQuestion[]
}) =>
  json<{ applicationId: string | null; answers: AutofillAnswer[] }>('/autofill/answers', {
    method: 'POST',
    body: JSON.stringify(body),
  })

/** The default résumé as a PDF, or null when the user has none. */
export async function fetchDefaultResume(): Promise<{ name: string; blob: Blob } | null> {
  const list = await json<{ id: string; isDefault: boolean; originalFilename: string | null; label: string }[]>('/resumes')
  const resume = list.find((r) => r.isDefault) ?? list[0]
  if (!resume) return null
  const blob = await (await authed(`/resumes/${resume.id}/file`)).blob()
  return { name: resume.originalFilename ?? `${resume.label}.pdf`, blob }
}
