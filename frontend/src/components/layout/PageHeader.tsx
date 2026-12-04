import type { ReactNode } from 'react'

export function PageHeader({ title, start, children }: { title: string; start?: ReactNode; children?: ReactNode }) {
  return (
    <header className="flex min-h-14 flex-wrap items-center gap-2.5 border-b border-line px-6 py-2.5">
      <h1 className="mr-1.5 text-[15px] font-semibold">{title}</h1>
      {start}
      <div className="flex-1" />
      {children}
    </header>
  )
}
