# Hirelane

**Your job search, in one lane.**
A self-hosted, open-source job application tracker with optional local AI.

[![CI](https://github.com/osmanbuildsdev/hirelane/actions/workflows/ci.yml/badge.svg)](https://github.com/osmanbuildsdev/hirelane/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-1E6B52.svg)](LICENSE)

> Status: v0.1, first release. Feedback and bug reports are welcome.

## Why Hirelane?

- **Free and open source.** MIT licensed.
- **Your data stays with you.** One `docker compose up` on your own machine or server.
- **Local AI.** Résumé-to-posting match scores with Ollama; nothing leaves your machine.

## Features

- **Kanban board and table** for every application, with drag and drop, search and filters
- **Timeline and notes** on each application
- **Résumé library**: know which version you sent where, and which one gets replies
- **AI match score** between your résumé and a posting, with missing skills and honest suggestions
- **Follow-up reminders** when an application goes quiet
- **Dashboard**: response rate, time to reply, which sources actually answer
- **Browser extension**: save the posting you are looking at in one click
- **English and Turkish**

## Quick start

```bash
git clone https://github.com/osmanbuildsdev/hirelane.git && cd hirelane
cp .env.example .env        # set POSTGRES_PASSWORD and HIRELANE_JWT_SECRET (openssl rand -base64 48)
docker compose up -d        # open http://localhost:3000
```

With local AI: set `HIRELANE_AI_PROVIDER=ollama` in `.env`, then `docker compose --profile ai up -d`.
The first start downloads the model (about 5 GB for `llama3.1:8b`).

Want to look around first? Set `HIRELANE_DEMO=true` and sign in as `demo@hirelane.dev` /
`hirelane-demo` to see 25 sample applications. Do not use the demo flag on a real server.

Upgrade: `docker compose pull && docker compose up -d`. Data lives in the `pgdata` and `uploads`
volumes; back them up with `docker compose exec postgres pg_dump -U hirelane hirelane > backup.sql`.

## Stack

| Layer    | Tech                                                                 |
| -------- | -------------------------------------------------------------------- |
| Backend  | Java 21, Spring Boot 4.1, Spring Security (JWT), JPA, Flyway, PostgreSQL 16 |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS 4, TanStack Query, react-i18next |
| AI       | Spring AI 2.1 (Ollama, Google Gemini or OpenAI), Apache PDFBox |
| Extension | Chrome Manifest V3, TypeScript, no runtime dependencies |
| Tests    | JUnit 5, Testcontainers, Vitest, Testing Library                     |

## Local development

Requirements: JDK 21+, Node 24, Docker.

```bash
# 1. Database
docker compose -f docker-compose.dev.yml up -d

# 2. API on http://localhost:8080 (Swagger UI at /api/docs)
cd backend && ./gradlew bootRun

# 3. Web app on http://localhost:5173 (proxies /api to the backend)
cd frontend && npm ci && npm run dev
```

Useful commands:

```bash
cd backend && ./gradlew build              # format check, all tests (needs Docker), coverage ≥ 70%
cd backend && ./gradlew test -PskipIT      # unit tests only, no Docker
cd backend && ./gradlew spotlessApply      # format Java code
cd frontend && npm run lint && npm run typecheck && npm test
cd extension && npm run lint && npm test
```

More: [architecture](docs/ARCHITECTURE.md), [contributing](CONTRIBUTING.md), [security](SECURITY.md).

## AI matching

Off by default. Pick one provider with environment variables:

```bash
# Local, nothing leaves your machine
HIRELANE_AI_PROVIDER=ollama            # run: docker compose -f docker-compose.dev.yml --profile ai up -d
                                       # then: docker exec -it <ollama> ollama pull llama3.1:8b
# or a hosted model
HIRELANE_AI_PROVIDER=google-genai  GEMINI_API_KEY=...
HIRELANE_AI_PROVIDER=openai        OPENAI_API_KEY=...
HIRELANE_AI_MODEL=...                  # optional override
```

The match compares a résumé with the job description and returns a 0–100 score, matched and missing
skills, and at most three suggestions that never invent experience. Results are cached per résumé
text, posting text and model, so re-opening an application does not call the model again.

## Browser extension

```bash
cd extension && npm ci && npm run build
```

In Chrome open `chrome://extensions`, turn on Developer mode, choose **Load unpacked** and select
`extension/dist`. Sign in with the address you open Hirelane at (for example `localhost:3000`).
The extension reads a page only when you click its button. It needs no access to other sites: your
Hirelane server accepts it through CORS.

## API

All endpoints live under `/api/v1`. Errors use [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457).
The OpenAPI document is served at `/api/v1/openapi`.

| Method | Path                | Description                                   |
| ------ | ------------------- | --------------------------------------------- |
| POST   | `/auth/register`    | Create an account, returns tokens             |
| POST   | `/auth/login`       | Returns an access token (15 min) and refresh token (14 days) |
| POST   | `/auth/refresh`     | Rotates the refresh token                     |
| POST   | `/auth/logout`      | Revokes the refresh token                     |
| GET    | `/me`               | Current user and settings                     |
| PATCH  | `/me/settings`      | Update name, language, reminders, AI provider |
| GET    | `/applications`     | Filter (`status`, `source`, `q`), sort and page applications |
| GET    | `/applications/board` | All applications ordered by column and position |
| POST   | `/applications`     | Create; the company is matched by name or created |
| GET    | `/applications/{id}` | One application                              |
| PATCH  | `/applications/{id}` | Partial update                               |
| PATCH  | `/applications/{id}/move` | Move to a status column and index (kanban drag and drop) |
| DELETE | `/applications/{id}` | Delete with its timeline                     |
| GET    | `/applications/{id}/events` | Timeline, newest first                |
| POST   | `/applications/{id}/notes` | Add a note to the timeline             |
| GET    | `/companies?q=`     | Company autocomplete                          |
| GET    | `/resumes`          | Résumés with usage counts                     |
| POST   | `/resumes`          | Upload a PDF (multipart `file`, max 5 MB)     |
| GET    | `/resumes/{id}/file` | Download the PDF                             |
| PATCH  | `/resumes/{id}`     | Rename or make default                        |
| DELETE | `/resumes/{id}`     | Delete (applications keep their history)      |
| GET    | `/ai/status`        | Whether AI is on, which provider and model    |
| POST   | `/applications/{id}/match` | Résumé vs. posting match (cached)      |
| GET    | `/applications/{id}/match/latest` | Last result, or 204             |
| POST   | `/capture`          | Used by the extension: save a posting, never twice |
| GET    | `/stats/overview?days=` | Sent, response rate, interviews, offers, median days to reply |
| GET    | `/stats/sources?days=` | Response rate per source                   |
| GET    | `/stats/activity?weeks=` | Applications sent per week               |
| GET    | `/reminders`        | Follow-ups due now                            |
| PATCH  | `/reminders/{id}`   | Mark done or dismiss                          |
| POST   | `/reminders/{id}/snooze` | Postpone by 1–30 days                    |

## Security notes

- Passwords are hashed with BCrypt (cost 12).
- Refresh tokens are stored as SHA-256 hashes and rotated on every use. Reusing an old refresh token revokes every session of that user.
- Login responses are identical for unknown emails and wrong passwords.
- Every query is scoped to the signed-in user. Another user's application id behaves exactly like a missing one (404), which integration tests check for every endpoint.
- Board moves run under a per-user PostgreSQL advisory lock, so two tabs dragging at once cannot corrupt card order.
- Uploads are checked by content (PDF signature), not by name or declared type, capped at 5 MB, and stored under generated names.
- Login, registration and AI matching are rate limited.
- AI output is treated as untrusted: scores are clamped, lists de-duplicated and capped.

## License

[MIT](LICENSE)
