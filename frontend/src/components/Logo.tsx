/**
 * The Hirelane mark: the two uprights of the H are board columns, the curve between them is an
 * application moving from one stage to the next.
 */
export function Logo({ size = 26 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 16 16" className="shrink-0" aria-hidden="true">
      <path
        fill="#1E6B52"
        d="M3.45 0H12.55A3.45 3.45 0 0 1 16 3.45V12.55A3.45 3.45 0 0 1 12.55 16H3.45A3.45 3.45 0 0 1 0 12.55V3.45A3.45 3.45 0 0 1 3.45 0Z"
      />
      <path fill="#FAFAF9" d="M3 3H5.55V8.22C7.37 8.04 8.16 5.67 10.45 5.38V3H13V13H10.45V7.78C8.63 7.96 7.84 10.33 5.55 10.62V13H3Z" />
    </svg>
  )
}
