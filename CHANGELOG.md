# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/).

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
