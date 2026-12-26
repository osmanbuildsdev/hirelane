/** The HirePerch mark: a P that is also a bird's head, sitting on its perch. */
export function Logo({ size = 26 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 512 512" className="shrink-0" aria-hidden="true">
      <rect width="512" height="512" rx="112" fill="#1E6B52" />
      <path fill="#FAFAF9" fillRule="evenodd" d="M138 372V184A112 112 0 0 1 354 142L430 190L356 222A112 112 0 0 1 214 290V372ZM250 144a40 40 0 1 0 .1 0Z" />
      <path fill="#5FE0B5" d="M113 390H399a21 21 0 0 1 0 42H113a21 21 0 0 1 0-42Z" />
    </svg>
  )
}
