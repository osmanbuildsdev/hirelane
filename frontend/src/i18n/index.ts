import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import en from './en.json'
import tr from './tr.json'
import { moveStorageKey } from '@/lib/legacyStorage'

export const LANGUAGES = ['en', 'tr'] as const
export type Language = (typeof LANGUAGES)[number]

moveStorageKey('hirelane.lang', 'hireperch.lang')

const stored = typeof localStorage !== 'undefined' ? localStorage.getItem('hireperch.lang') : null
const browser = typeof navigator !== 'undefined' && navigator.language.startsWith('tr') ? 'tr' : 'en'

void i18n.use(initReactI18next).init({
  resources: { en: { translation: en }, tr: { translation: tr } },
  lng: stored === 'en' || stored === 'tr' ? stored : browser,
  fallbackLng: 'en',
  interpolation: { escapeValue: false },
})

export function setLanguage(lang: Language) {
  localStorage.setItem('hireperch.lang', lang)
  document.documentElement.lang = lang
  void i18n.changeLanguage(lang)
}

export default i18n
