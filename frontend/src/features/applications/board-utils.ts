import type { Application, ApplicationStatus } from './types'
import { STATUSES } from './types'

export type Columns = Record<ApplicationStatus, Application[]>

export function groupByStatus(apps: Application[]): Columns {
  const columns = Object.fromEntries(STATUSES.map((s) => [s, [] as Application[]])) as Columns
  for (const app of apps) columns[app.status].push(app)
  for (const s of STATUSES) columns[s].sort((a, b) => a.boardPosition - b.boardPosition)
  return columns
}

/**
 * Same algorithm as the server's move endpoint, applied locally for an optimistic update:
 * take the card out, insert it at `toIndex` in `toStatus`, renumber both columns.
 */
export function applyMove(apps: Application[], id: string, toStatus: ApplicationStatus, toIndex: number): Application[] {
  const moving = apps.find((a) => a.id === id)
  if (!moving) return apps
  const columns = groupByStatus(apps.filter((a) => a.id !== id))
  const target = columns[toStatus]
  const index = Math.max(0, Math.min(toIndex, target.length))
  target.splice(index, 0, { ...moving, status: toStatus })
  return STATUSES.flatMap((s) => columns[s].map((a, i) => (a.boardPosition === i && a.status === s ? a : { ...a, boardPosition: i })))
}

export function daysSince(iso: string, now = Date.now()): number {
  return Math.max(0, Math.floor((now - new Date(iso).getTime()) / 86_400_000))
}

/** An application waits for a reply when it was sent and nothing happened for `followUpDays`. */
export function needsFollowUp(app: Application, followUpDays: number, now = Date.now()): boolean {
  return app.status === 'APPLIED' && daysSince(app.lastActivityAt, now) >= followUpDays
}
