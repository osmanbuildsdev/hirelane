/// <reference types="vitest/config" />
import { resolve } from 'node:path'
import { defineConfig } from 'vite'

// Popup build. The content script is built separately as one self-contained file
// (vite.content.config.ts) because chrome.scripting.executeScript cannot load ES modules.
export default defineConfig({
  root: 'src/popup',
  publicDir: resolve(import.meta.dirname, 'public'),
  build: {
    outDir: resolve(import.meta.dirname, 'dist'),
    emptyOutDir: true,
    rolldownOptions: {
      input: resolve(import.meta.dirname, 'src/popup/popup.html'),
    },
  },
  test: {
    root: import.meta.dirname,
    environment: 'jsdom',
  },
})
