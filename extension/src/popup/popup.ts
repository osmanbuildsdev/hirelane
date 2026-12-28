import type { AutofillResult } from '../background'
import type { CapturedJob } from '../content/types'
import { ApiError, capture, clearSession, LAST_CAPTURE, lastLogin, loadSession, pairWithCode, signIn } from './api'
import { t } from './i18n'

const $ = <T extends HTMLElement>(id: string) => document.getElementById(id) as T
const loginForm = $<HTMLFormElement>('login')
const captureForm = $<HTMLFormElement>('capture')
const message = $<HTMLParagraphElement>('message')
const reading = $<HTMLParagraphElement>('reading')
const done = $<HTMLDivElement>('done')
const signOut = $<HTMLButtonElement>('sign-out')
const saveButton = $<HTMLButtonElement>('save')
const autofillSection = $<HTMLElement>('autofill')
const fillButton = $<HTMLButtonElement>('fill')
const openProfile = $<HTMLAnchorElement>('open-profile')
const tips = $<HTMLElement>('tips')
const field = (id: string) => $<HTMLInputElement>(id)

let captured: CapturedJob | null = null

document.documentElement.lang = chrome.i18n.getUILanguage().startsWith('tr') ? 'tr' : 'en'
document.querySelectorAll<HTMLElement>('[data-i18n]').forEach((el) => {
  el.textContent = t(el.dataset.i18n as Parameters<typeof t>[0])
})

function show(view: 'login' | 'reading' | 'capture' | 'done' | 'none') {
  loginForm.hidden = view !== 'login'
  reading.hidden = view !== 'reading'
  captureForm.hidden = view !== 'capture'
  done.hidden = view !== 'done'
  autofillSection.hidden = view === 'login' || view === 'reading'
  tips.hidden = view === 'login' || view === 'reading'
}

function say(text: string | null, ok = false) {
  message.hidden = !text
  message.textContent = text ?? ''
  message.classList.toggle('ok', ok)
}

/** Reads the active tab with the content script. activeTab grants this for the current tab only. */
async function readActiveTab(): Promise<CapturedJob> {
  const [tab] = await chrome.tabs.query({ active: true, currentWindow: true })
  if (!tab?.id || !tab.url || !/^https?:/.test(tab.url)) throw new Error('unreadable')
  const target = { tabId: tab.id }
  await chrome.scripting.executeScript({ target, files: ['content.js'] })
  const [result] = await chrome.scripting.executeScript({ target, func: () => window.__hirePerchCapture })
  const value = result?.result as CapturedJob | { error: string } | undefined
  if (!value || 'error' in value) throw new Error('unreadable')
  return value
}

async function startCapture() {
  show('reading')
  try {
    captured = await readActiveTab()
  } catch {
    show('none')
    say(t('cantRead'))
    return
  }
  field('title').value = captured.title
  field('company').value = captured.companyName
  field('location').value = captured.location
  field('url').value = captured.url
  $('description-size').textContent = captured.description
    ? t('chars', { n: captured.description.length.toLocaleString() })
    : t('none')
  show('capture')
  ;(captured.title ? field('company') : field('title')).focus()
}

const signInButton = $<HTMLButtonElement>('sign-in')
const toggleLogin = $<HTMLButtonElement>('toggle-login')
let usePassword = false

/** A connection code is the default; email and password stay one click away. */
function setLoginMode(password: boolean) {
  usePassword = password
  $('code-fields').hidden = password
  $('password-fields').hidden = !password
  signInButton.textContent = t(password ? 'signIn' : 'connect')
  toggleLogin.textContent = t(password ? 'useCode' : 'usePassword')
}
setLoginMode(false)

toggleLogin.addEventListener('click', () => {
  setLoginMode(!usePassword)
  say(null)
  ;(usePassword ? field('email') : field('code')).focus()
})

loginForm.addEventListener('submit', async (e) => {
  e.preventDefault()
  say(null)
  const button = signInButton
  if (!usePassword && field('code').value.replace(/[\s-]/g, '').length !== 6) return say(t('codeLength'))
  button.disabled = true
  try {
    if (usePassword) await signIn(field('server').value, field('email').value.trim(), field('password').value)
    else await pairWithCode(field('server').value, field('code').value)
    field('password').value = ''
    field('code').value = ''
    signOut.hidden = false
    await startCapture()
  } catch (err) {
    if (err instanceof ApiError) say(err.message)
    else say(t('unreachable'))
  } finally {
    button.disabled = false
  }
})

captureForm.addEventListener('submit', async (e) => {
  e.preventDefault()
  if (!captured) return
  const job: CapturedJob = {
    ...captured,
    title: field('title').value.trim(),
    companyName: field('company').value.trim(),
    location: field('location').value.trim(),
    url: field('url').value.trim(),
  }
  if (!job.title || !job.companyName) return say(t('required'))
  say(null)
  saveButton.disabled = true
  saveButton.textContent = t('saving')
  try {
    const result = await capture(job)
    await chrome.storage.session.set({ [LAST_CAPTURE]: { id: result.application.id, at: Date.now() } }).catch(() => undefined)
    const session = await loadSession()
    $<HTMLAnchorElement>('open').href = `${session?.server ?? ''}/applications?app=${encodeURIComponent(result.application.id)}`
    say(result.created ? t('saved') : t('already'), true)
    show('done')
  } catch (err) {
    if (err instanceof ApiError && err.status === 401) {
      signOut.hidden = true
      show('login')
      say(t('signedOut'))
    } else say(err instanceof ApiError ? err.message : t('unreachable'))
  } finally {
    saveButton.disabled = false
    saveButton.textContent = t('save')
  }
})

fillButton.addEventListener('click', async () => {
  const [tab] = await chrome.tabs.query({ active: true, currentWindow: true })
  if (!tab?.id) return
  say(null)
  openProfile.hidden = true
  fillButton.disabled = true
  fillButton.textContent = t('filling')
  try {
    // The worker does the work, so it finishes even if this popup closes.
    const r = (await chrome.runtime.sendMessage({ type: 'hireperch.autofill', tabId: tab.id })) as AutofillResult | undefined
    if (!r) say(t('unreachable'))
    else if (r.ok) say(t('doneSummary', { n: r.filled }), true)
    else if (r.error === 'signedOut') {
      signOut.hidden = true
      show('login')
      say(t('signedOut'))
    } else if (r.error === 'emptyProfile') {
      say(t('emptyProfile'))
      openProfile.href = `${(await loadSession())?.server ?? ''}/profile`
      openProfile.hidden = false
    } else if (r.error === 'noForm') say(t('noForm'))
    else if (r.error === 'unreadable') say(t('cantRead'))
    else say(r.message ?? t('unreachable'))
  } finally {
    fillButton.disabled = false
    fillButton.textContent = t('fillForm')
  }
})

signOut.addEventListener('click', async () => {
  await clearSession()
  signOut.hidden = true
  say(null)
  show('login')
})

/** Ways to save without this window, and how to pin it, using the user's real shortcut. */
async function fillTips() {
  try {
    const settings = await chrome.action.getUserSettings()
    if (!settings.isOnToolbar) {
      $('tip-pin').textContent = t('tipPin')
      $('tip-pin').hidden = false
    }
  } catch {
    // Older Chrome: no way to know, so say nothing.
  }
  let key = ''
  try {
    key = (await chrome.commands.getAll()).find((c) => c.name === 'save-posting')?.shortcut ?? ''
  } catch {
    // keep the shortcut-free tip
  }
  $('tip-shortcut').textContent = key ? t('tipShortcut', { key }) : t('tipNoShortcut')
}

void fillTips()

void (async () => {
  const session = await loadSession()
  if (session) {
    signOut.hidden = false
    await startCapture()
  } else {
    const last = await lastLogin()
    field('server').value = last?.server.replace(/^https?:\/\//, '') ?? 'localhost:3000'
    field('email').value = last?.email ?? ''
    show('login')
    ;(last ? field('code') : field('server')).focus()
  }
})()
