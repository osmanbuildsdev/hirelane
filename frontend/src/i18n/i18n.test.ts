import { describe, expect, it } from 'vitest'
import en from './en.json'
import tr from './tr.json'

type Tree = { [k: string]: string | Tree }

function keys(tree: Tree, prefix = ''): string[] {
  return Object.entries(tree).flatMap(([k, v]) => (typeof v === 'string' ? [`${prefix}${k}`] : keys(v, `${prefix}${k}.`)))
}

const placeholders = (s: string) => [...s.matchAll(/\{\{(\w+)\}\}/g)].map((m) => m[1]).sort()

function lookup(tree: Tree, path: string): string {
  return path.split('.').reduce<string | Tree>((node, k) => (node as Tree)[k]!, tree) as string
}

describe('translations', () => {
  it('Turkish and English have the same keys', () => {
    expect(keys(tr as Tree).sort()).toEqual(keys(en as Tree).sort())
  })

  it('every translation keeps the same placeholders', () => {
    for (const key of keys(en as Tree)) {
      expect(placeholders(lookup(tr as Tree, key)), key).toEqual(placeholders(lookup(en as Tree, key)))
    }
  })
})
