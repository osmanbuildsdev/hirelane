import { beforeEach, expect, it, vi } from 'vitest'
import { lastLogin, loadSession } from './api'

let store: Record<string, unknown>

beforeEach(() => {
  store = {}
  vi.stubGlobal('chrome', {
    storage: {
      local: {
        get: async (keys: string[]) => Object.fromEntries(keys.filter((k) => k in store).map((k) => [k, store[k]])),
        set: async (items: Record<string, unknown>) => void Object.assign(store, items),
        remove: async (key: string) => void delete store[key],
      },
    },
  })
})

const session = (email: string) => ({ server: 'http://localhost:3000', email, accessToken: 'a', refreshToken: 'r' })

it('moves the session and last sign-in saved under the Hirelane keys', async () => {
  store = { 'hirelane.session': session('a@example.com'), 'hirelane.last': { server: 's', email: 'a@example.com' } }
  expect(await loadSession()).toEqual(session('a@example.com'))
  expect(await lastLogin()).toEqual({ server: 's', email: 'a@example.com' })
  expect(Object.keys(store).sort()).toEqual(['hireperch.last', 'hireperch.session'])
})

it('prefers a session already saved under the new key', async () => {
  store = { 'hirelane.session': session('old@example.com'), 'hireperch.session': session('new@example.com') }
  expect((await loadSession())?.email).toBe('new@example.com')
  expect(store).toEqual({ 'hireperch.session': session('new@example.com') })
})

it('is signed out when nothing is stored', async () => {
  expect(await loadSession()).toBeNull()
})
