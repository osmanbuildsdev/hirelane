/** Moves a localStorage value from the key it had when the app was called Hirelane, once. */
export function moveStorageKey(oldKey: string, newKey: string) {
  if (typeof localStorage === 'undefined') return
  const old = localStorage.getItem(oldKey)
  if (old === null) return
  if (localStorage.getItem(newKey) === null) localStorage.setItem(newKey, old)
  localStorage.removeItem(oldKey)
}
