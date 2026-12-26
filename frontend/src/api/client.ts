import { useAuthStore } from '@/features/auth/store'

/** RFC 9457 Problem Details, as returned by the HirePerch API. */
export type Problem = {
  status: number
  title?: string
  detail?: string
  errors?: { field: string; message: string }[]
}

export class ApiError extends Error {
  readonly problem: Problem
  constructor(problem: Problem) {
    super(problem.detail ?? problem.title ?? `HTTP ${problem.status}`)
    this.problem = problem
  }
  get status() {
    return this.problem.status
  }
}

export type TokenResponse = {
  accessToken: string
  refreshToken: string
  tokenType: 'Bearer'
  expiresIn: number
}

const BASE = '/api/v1'

let refreshInFlight: Promise<boolean> | null = null

/** One refresh at a time, even when several requests hit 401 together. */
function refreshTokens(): Promise<boolean> {
  refreshInFlight ??= (async () => {
    const { refreshToken, setTokens, clear } = useAuthStore.getState()
    if (!refreshToken) return false
    try {
      const res = await fetch(`${BASE}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken }),
      })
      if (!res.ok) {
        clear()
        return false
      }
      setTokens((await res.json()) as TokenResponse)
      return true
    } catch {
      return false
    }
  })().finally(() => {
    refreshInFlight = null
  })
  return refreshInFlight
}

async function toError(res: Response): Promise<ApiError> {
  try {
    return new ApiError({ status: res.status, ...((await res.json()) as Omit<Problem, 'status'>) })
  } catch {
    return new ApiError({ status: res.status })
  }
}

type RequestOptions = { method?: string; body?: unknown; form?: FormData; auth?: boolean }

async function request(path: string, { method = 'GET', body, form, auth = true }: RequestOptions, accept: string) {
  const send = () => {
    const headers: Record<string, string> = { Accept: accept }
    // For FormData the browser sets the multipart boundary itself.
    if (body !== undefined) headers['Content-Type'] = 'application/json'
    const token = useAuthStore.getState().accessToken
    if (auth && token) headers.Authorization = `Bearer ${token}`
    return fetch(`${BASE}${path}`, {
      method,
      headers,
      body: form ?? (body === undefined ? undefined : JSON.stringify(body)),
    })
  }

  let res = await send()
  if (res.status === 401 && auth && (await refreshTokens())) {
    res = await send()
  }
  if (!res.ok) throw await toError(res)
  return res
}

export async function api<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const res = await request(path, options, 'application/json')
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

/** Authenticated file download (an <a href> cannot send the bearer token). */
export async function apiBlob(path: string): Promise<Blob> {
  const res = await request(path, {}, '*/*')
  return res.blob()
}
