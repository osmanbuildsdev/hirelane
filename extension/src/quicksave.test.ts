import { describe as group, expect, it } from 'vitest'
import type { CapturedJob } from './content/types'
import { describe, isComplete } from './quicksave'

const job = (over: Partial<CapturedJob> = {}): CapturedJob => ({
  url: 'https://jobs.example.com/1',
  title: 'Backend Engineer',
  companyName: 'Northwind Labs',
  location: '',
  description: '',
  ...over,
})

group('isComplete', () => {
  it('needs both the role and the company', () => {
    expect(isComplete(job())).toBe(true)
    expect(isComplete(job({ title: ' ' }))).toBe(false)
    expect(isComplete(job({ companyName: '' }))).toBe(false)
    expect(isComplete(null)).toBe(false)
  })
})

group('describe', () => {
  it('names the posting when it was saved or already there', () => {
    expect(describe({ kind: 'saved', job: job() })).toEqual({
      key: 'quickSaved',
      vars: { job: 'Backend Engineer · Northwind Labs' },
      tone: 'ok',
      badge: '✓',
    })
    expect(describe({ kind: 'already', job: job() })?.key).toBe('quickAlready')
  })

  it('warns, with a badge, when it could not save', () => {
    expect(describe({ kind: 'incomplete' })).toMatchObject({ key: 'quickIncomplete', tone: 'warn', badge: '!' })
    expect(describe({ kind: 'signedOut' })).toMatchObject({ key: 'quickSignedOut', tone: 'warn' })
    expect(describe({ kind: 'failed', message: 'HTTP 500' })).toMatchObject({ key: 'quickFailed', vars: { error: 'HTTP 500' } })
  })

  it('has no page notice where the page cannot be scripted', () => {
    expect(describe({ kind: 'unreadable' })).toBeNull()
  })
})
