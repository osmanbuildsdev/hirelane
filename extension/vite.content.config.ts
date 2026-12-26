import { resolve } from 'node:path'
import { defineConfig } from 'vite'

// Scripts that must be one self-contained classic file each: chrome.scripting.executeScript
// cannot load ES modules, and a classic service worker cannot either. One build per --mode.
const ENTRIES: Record<string, { entry: string; name: string }> = {
  content: { entry: 'src/content/index.ts', name: 'HirePerchContent' },
  autofill: { entry: 'src/autofill/index.ts', name: 'HirePerchAutofill' },
  background: { entry: 'src/background.ts', name: 'HirePerchBackground' },
}

export default defineConfig(({ mode }) => {
  const target = ENTRIES[mode] ?? ENTRIES.content!
  const file = mode in ENTRIES ? mode : 'content'
  return {
    publicDir: false,
    build: {
      outDir: resolve(import.meta.dirname, 'dist'),
      emptyOutDir: false,
      lib: {
        entry: resolve(import.meta.dirname, target.entry),
        formats: ['iife'],
        name: target.name,
        fileName: () => `${file}.js`,
      },
    },
  }
})
