# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Changed

- **Hirelane is now called HirePerch** (Hirelane adı HirePerch olarak değişti), with a new logo.
  Environment variables start with `HIREPERCH_`; the old `HIRELANE_` names are read for one more
  release and log a warning at startup. The web app and the extension keep you signed in. The
  Docker project, database and image names changed too: existing installs should follow
  "Upgrading from Hirelane" in the README before updating, so they keep their data.

### Added

- Connect the extension with a one-time code from Settings → Connect the extension instead of
  typing a password into it. Codes are 6 digits, work once and expire after 10 minutes.
- Extension: save a posting without opening the popup, with the Alt+Shift+S shortcut or the
  right-click menu; a notice on the page and a badge on the icon confirm it. Alt+Shift+F and the
  right-click menu also fill forms. The popup suggests pinning the extension and shows the
  current shortcut.

- Profile page: personal details, links, work preferences, experience and education that the
  extension fills application forms with. It can be drafted from your résumé by the AI.
- Answer bank: your own answers to common application questions.
- Extension: "Fill this form" fills the application form on the open tab. Contact and work
  fields come straight from the profile, the résumé PDF is attached, and open questions get
  answers written by the AI for that posting from your profile, résumé and answer bank. Filled
  fields are highlighted (green: profile, yellow: AI, orange: weak AI answer). Nothing is
  submitted, and equal-opportunity and consent questions are never answered.
- `POST /api/v1/autofill/answers`, `GET`/`PUT /api/v1/profile`, `POST /api/v1/profile/import`
  and `/api/v1/answers`. Names, contact details, address, birth date and links are never part
  of an AI prompt.

## [0.1.0] - Unreleased

### Added

- Accounts with email and password; short-lived access tokens and rotated refresh tokens with
  reuse detection.
- Kanban board with drag and drop (mouse and keyboard), table view with filters, search, sorting
  and paging, and a detail drawer with timeline and notes.
- Résumé library: PDF upload, text extraction, a default résumé, and per-résumé reply rates.
- AI match between a résumé and a posting with Ollama, Google Gemini or OpenAI: score, matched
  and missing skills, suggestions. Cached per input and off by default.
- Follow-up reminders for applications without a reply, with snooze.
- Dashboard: response rate, interviews, median time to reply, pipeline, weekly activity and
  response rate by source.
- Chrome extension (Manifest V3) that saves the open posting, using schema.org JSON-LD plus
  LinkedIn and Kariyer.net parsers.
- English and Turkish interface.
- Docker images for amd64 and arm64, and a one-command `docker compose` setup with an optional
  Ollama profile.
