export function Logo({ size = 26 }: { size?: number }) {
  return (
    <span
      className="flex shrink-0 items-center justify-center rounded-control bg-ink text-white"
      style={{ width: size, height: size }}
    >
      <svg width={size * 0.55} height={size * 0.55} viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden="true">
        <path d="M5 2.5v11M11 2.5v11" />
        <path d="M8 3.5v1.5M8 7.25v1.5M8 11v1.5" />
      </svg>
    </span>
  )
}
