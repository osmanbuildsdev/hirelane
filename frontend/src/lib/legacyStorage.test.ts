import { expect, it } from 'vitest'
import { moveStorageKey } from './legacyStorage'

it('moves an old value to the new key', () => {
  localStorage.setItem('old', 'x')
  moveStorageKey('old', 'new')
  expect(localStorage.getItem('new')).toBe('x')
  expect(localStorage.getItem('old')).toBeNull()
})

it('keeps a value already under the new key', () => {
  localStorage.setItem('old', 'x')
  localStorage.setItem('new', 'y')
  moveStorageKey('old', 'new')
  expect(localStorage.getItem('new')).toBe('y')
  expect(localStorage.getItem('old')).toBeNull()
})

it('does nothing without an old value', () => {
  moveStorageKey('old', 'new')
  expect(localStorage.getItem('new')).toBeNull()
})
