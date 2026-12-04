import { useCallback } from 'react'
import { useSearchParams } from 'react-router'

/** The open application lives in the URL (?app=<id>) so it can be linked and closed with Back. */
export function useOpenApplication() {
  const [params, setParams] = useSearchParams()
  const id = params.get('app')
  const open = useCallback(
    (next: string) =>
      setParams((p) => {
        p.set('app', next)
        return p
      }),
    [setParams],
  )
  const close = useCallback(
    () =>
      setParams((p) => {
        p.delete('app')
        return p
      }),
    [setParams],
  )
  return { id, open, close }
}
