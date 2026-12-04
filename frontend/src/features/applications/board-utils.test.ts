import { describe, expect, it } from 'vitest'
import { applyMove, groupByStatus, needsFollowUp } from './board-utils'
import type { Application, ApplicationStatus } from './types'

let n = 0
const app = (status: ApplicationStatus, boardPosition: number, id = `a${n++}`): Application => ({
  id,
  company: { id: 'c', name: 'Acme', website: null },
  title: 'Engineer',
  jobUrl: null,
  source: null,
  status,
  boardPosition,
  workMode: null,
  location: null,
  salaryMin: null,
  salaryMax: null,
  currency: null,
  description: null,
  notes: null,
  resumeId: null,
  appliedAt: null,
  lastActivityAt: '2026-12-01T00:00:00Z',
  createdAt: '2026-12-01T00:00:00Z',
  updatedAt: '2026-12-01T00:00:00Z',
})

const ids = (apps: Application[], status: ApplicationStatus) => groupByStatus(apps)[status].map((a) => a.id)

describe('applyMove', () => {
  const board = [app('SAVED', 0, 's0'), app('SAVED', 1, 's1'), app('SAVED', 2, 's2'), app('APPLIED', 0, 'p0')]

  it('reorders within a column', () => {
    const next = applyMove(board, 's0', 'SAVED', 2)
    expect(ids(next, 'SAVED')).toEqual(['s1', 's2', 's0'])
    expect(groupByStatus(next).SAVED.map((a) => a.boardPosition)).toEqual([0, 1, 2])
  })

  it('moves across columns and renumbers both', () => {
    const next = applyMove(board, 's1', 'APPLIED', 0)
    expect(ids(next, 'SAVED')).toEqual(['s0', 's2'])
    expect(ids(next, 'APPLIED')).toEqual(['s1', 'p0'])
    expect(groupByStatus(next).APPLIED.map((a) => a.boardPosition)).toEqual([0, 1])
  })

  it('clamps an index past the end', () => {
    expect(ids(applyMove(board, 's0', 'APPLIED', 99), 'APPLIED')).toEqual(['p0', 's0'])
  })

  it('does not mutate the input', () => {
    const copy = structuredClone(board)
    applyMove(board, 's0', 'APPLIED', 0)
    expect(board).toEqual(copy)
  })
})

describe('needsFollowUp', () => {
  const now = new Date('2026-12-10T00:00:00Z').getTime()
  it('flags applied cards with no activity for the configured days', () => {
    expect(needsFollowUp(app('APPLIED', 0), 7, now)).toBe(true)
    expect(needsFollowUp(app('APPLIED', 0), 10, now)).toBe(false)
    expect(needsFollowUp(app('INTERVIEW', 0), 7, now)).toBe(false)
  })
})
