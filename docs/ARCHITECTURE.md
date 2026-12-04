# Architecture

```
Browser extension ──┐
                    ├──  nginx (web app + /api proxy)  ──  Spring Boot API  ──  PostgreSQL
Web app (React) ────┘                                            │
                                                                 └── AI provider (Ollama / Gemini / OpenAI)
```

## Backend: a modular monolith

Code is grouped by feature, not by layer. Each package owns its entity, repository, service,
controller and DTOs:

| Package | Responsibility |
|---|---|
| `auth` | Register, login, refresh-token rotation, logout |
| `user` | Profile and settings (`/me`) |
| `application` | Applications, board moves, timeline events, notes |
| `company` | Per-user companies, matched by name |
| `resume` | PDF upload, storage, text extraction |
| `ai` | Keyword extraction, model calls, cached match results |
| `capture` | Endpoint for the browser extension |
| `reminder` | Follow-up reminders and the hourly job |
| `stats` | Dashboard queries |
| `demo` | Optional demo data |
| `common`, `config` | Errors (RFC 9457), rate limiting, security, scheduling |

## Decisions

- **Ownership on every query.** Repositories look rows up by id *and* user id. Another user's id
  behaves like a missing one (404). Integration tests check this for every endpoint.
- **Board order** is a dense `board_position` per status column. Moves and deletes shift
  neighbours inside one transaction under a per-user PostgreSQL advisory lock.
- **Timeline as events.** Status changes and notes are append-only rows in `application_events`;
  the dashboard reads replies from them, so a later withdrawal does not erase a reply.
- **AI outside transactions.** Inputs are read in short transactions, the model is called
  without holding a connection, and the result is saved afterwards. Results are cached by a hash
  of résumé text, posting text and model. Model output is clamped and de-duplicated.
- **Scheduling.** The reminder job is guarded by ShedLock so several instances run it once.
- **Statistics in SQL.** Dashboard queries use PostgreSQL features (`FILTER`, `percentile_cont`,
  `generate_series`) through `JdbcClient` instead of the ORM.

## Frontend

React with TanStack Query for server state (optimistic board moves with rollback), Zustand for the
session, react-i18next for English and Turkish. Screens load on demand. Design rules (one accent
colour, no gradients, borders over shadows) are tokens in `frontend/src/index.css`.

## Extension

Manifest V3 with only `activeTab`, `scripting` and `storage`, no host permissions. The API (and the
Vite dev server) accept the `chrome-extension://` origin through CORS; requesting a host permission
from the popup was removed because the prompt closes the popup mid sign-in. The content script runs only when the user opens the popup:
JSON-LD first, then a site parser, then page metadata.
