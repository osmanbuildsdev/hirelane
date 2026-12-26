<div align="center">

**English** · [Türkçe](README.tr.md)

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/01-hireperch.svg" />
  <img src="docs/readme/hireperch/en/01-hireperch.svg" alt="HirePerch: your job search, in one place. A self-hosted tracker that follows each application from saved posting to offer." width="100%" />
</picture>

A self-hosted, open-source job application tracker. Save postings from any job site, follow every
application on one board, and let a browser extension fill application forms from your own profile.
AI features are optional and can run on your own machine with Ollama.

[![CI](https://github.com/osmanbuildsdev/hireperch/actions/workflows/ci.yml/badge.svg)](https://github.com/osmanbuildsdev/hireperch/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-1E6B52.svg)](LICENSE)
![Java 21](https://img.shields.io/badge/Java-21-1E6B52?logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4.1-1E6B52?logo=springboot&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-1E6B52?logo=react&logoColor=white)
![Local AI](https://img.shields.io/badge/AI-Ollama_(local)-1E6B52?logo=ollama&logoColor=white)

[Quick start](#quick-start) · [Features](#features) · [Browser extension](#browser-extension) · [AI](#ai) · [Tech stack](#tech-stack) · [Development](#local-development) · [API](#api)

</div>

> Status: v0.1. Feedback and bug reports are welcome.

## Why HirePerch?

Job hunting across LinkedIn, Kariyer.net, company career pages and referrals gets messy fast: which
role did you apply to, with which résumé, and who never replied? Hosted trackers solve this but keep
your job search on their servers and charge for the useful parts.

- **Free and open source.** MIT licensed, no account on anyone else's server.
- **Your data lives on your server.** One `docker compose up` on your laptop or home server.
- **AI on your terms.** AI is off until you choose a provider. With [Ollama](https://ollama.com) it
  runs on your own machine; Google Gemini and OpenAI are supported too, and then the posting, your
  résumé text and your answers go to that provider. Your name, contact details, address, birth date
  and links go straight into form fields and are never part of a prompt.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/09-private.svg" />
  <img src="docs/readme/hireperch/en/09-private.svg" alt="Contact details go from your profile straight into form fields, while your answer bank goes to the AI. In this example the AI is a local Ollama model." width="100%" />
</picture>

## Features

### Track every application

Drag cards across **Saved → Applied → Interview → Offer**, or switch to a sortable table with search
and filters. Each application keeps its own timeline, notes, the résumé you sent, and an AI match
score against the posting.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/03-board.svg" />
  <img src="docs/readme/hireperch/en/03-board.svg" alt="You drag a card from Saved to Applied, Interview and Offer on the HirePerch board. Its notes, résumé and timeline stay with it." width="100%" />
</picture>

<details>
<summary>Screenshot: the board with demo data</summary>

<img src="docs/screenshots/board.png" alt="HirePerch board with applications in Saved, Applied, Interview and Offer columns" width="900">

</details>

<img src="docs/screenshots/application.png" alt="Application drawer with a résumé match score of 70, matched skills and a suggestion" width="900">

### See what works

The dashboard shows your response rate, how long companies take to reply, how far applications get,
and which sources actually answer.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/08-insights.svg" />
  <img src="docs/readme/hireperch/en/08-insights.svg" alt="Demo dashboard figures: 20 applications sent, 10 replies (50%), 5 interviews and a median reply time of 8 days." width="100%" />
</picture>

<details>
<summary>Screenshot: the dashboard with demo data</summary>

<img src="docs/screenshots/dashboard.png" alt="Dashboard with applications sent, response rate, pipeline, weekly activity and response rate by source" width="900">

</details>

Applications that go quiet show up as follow-up reminders. You choose how many days count as quiet
in Settings (7 by default). You decide what happens next: mark the reminder done, snooze it or
dismiss it.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/07-reminders.svg" />
  <img src="docs/readme/hireperch/en/07-reminders.svg" alt="Example follow-up reminder: Tandem Bank has not replied to a Java Developer application in 28 days." width="100%" />
</picture>

### Fill application forms

On an application form, click **Fill this form** in the extension. Contact fields, links, location and
your résumé PDF come straight from your profile. Open questions such as "Why do you want to work
here?" are answered by the AI for that posting, using your profile, your résumé and your own answers.

Every filled field is highlighted: **green** came from your profile, **yellow** was written by the AI,
**orange** is a weak answer worth a second look. HirePerch never presses submit, never overwrites what
you typed, and leaves some questions to you on purpose: how you heard about the job, work
authorization, visa and sponsorship, equal-opportunity surveys and consent boxes. Check the
highlighted fields, answer the blank ones yourself, then submit.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/05-form.svg" />
  <img src="docs/readme/hireperch/en/05-form.svg" alt="Fill this form puts profile details and the résumé into the form and an AI draft into an open question. How did you hear about us and work authorization stay blank, and you press Submit." width="100%" />
</picture>

<details>
<summary>Screenshot: a form filled by the extension</summary>

<img src="docs/screenshots/extension-autofill.png" alt="An application form filled by HirePerch: contact fields in green, AI answers in yellow, 'How did you hear about us' and work authorization left empty" width="900">

</details>

### Your profile and answer bank

Write your details once, or let the AI draft them from your résumé. The answer bank holds your own
answers to questions forms keep asking; the AI keeps their ideas and tone and rewrites them for each
posting.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/06-answers.svg" />
  <img src="docs/readme/hireperch/en/06-answers.svg" alt="A saved answer to Why work here? becomes an AI draft tailored to Kestrel Pay, marked for you to review before use." width="100%" />
</picture>

<details>
<summary>Screenshots: the profile page and the answer bank</summary>

<table>
  <tr>
    <td><img src="docs/screenshots/profile.png" alt="Profile page with personal details and links"></td>
    <td><img src="docs/screenshots/answer-bank.png" alt="Answer bank with two saved answers and suggested questions"></td>
  </tr>
</table>

</details>

Also included: a résumé library that shows which version gets replies, English and Turkish
interfaces, and a [REST API](#api) with OpenAPI docs.

## Quick start

You need [Docker](https://docs.docker.com/get-docker/).

```bash
git clone https://github.com/osmanbuildsdev/hireperch.git && cd hireperch
cp .env.example .env        # set POSTGRES_PASSWORD and HIREPERCH_JWT_SECRET (openssl rand -base64 48)
docker compose up -d --build
```

Open <http://localhost:3000> and create an account. The first build takes a few minutes. Once
releases are published you can drop `--build` and pull the prebuilt images instead.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/10-compose.svg" />
  <img src="docs/readme/hireperch/en/10-compose.svg" alt="docker compose up -d --build starts PostgreSQL, the Spring Boot API and the React web app; then open localhost:3000." width="100%" />
</picture>

**Want to look around first?** Set `HIREPERCH_DEMO=true` in `.env` and sign in as
`demo@hireperch.dev` / `hireperch-demo` to see 25 sample applications. Never use the demo flag on a
real server.

**With local AI:** set `HIREPERCH_AI_PROVIDER=ollama` in `.env`, then run
`docker compose --profile ai up -d --build`. The first start downloads the model; see [AI](#ai) for
smaller ones.

Upgrade with `git pull && docker compose up -d --build`. Your data lives in the `pgdata` and
`uploads` volumes. Back it up with:

```bash
docker compose exec postgres pg_dump -U hireperch hireperch > backup.sql
```

### Upgrading from Hirelane

HirePerch was called Hirelane. Docker names its volumes after the project, so tell it to keep using
the old ones **before** you upgrade. Your data stays where it is:

1. Back up: `docker compose exec postgres pg_dump -U hirelane hirelane > backup.sql`
2. Stop the old containers with `docker compose down`. Do not add `-v`: that deletes the volumes.
3. Add these lines to `.env`, or keep them if they are there. If you had set other `POSTGRES_*`
   values, keep yours:

   ```bash
   COMPOSE_PROJECT_NAME=hirelane   # keeps the hirelane_pgdata and hirelane_uploads volumes
   POSTGRES_DB=hirelane
   POSTGRES_USER=hirelane
   ```
4. Rename every `HIRELANE_*` variable in `.env` to `HIREPERCH_*`, keeping the values. The old names
   still work for one release, with a warning in the backend log.
5. Run `git pull && docker compose up -d --build`.

An empty app after upgrading means step 3 was missed. Nothing is lost: run `docker compose down`,
fix `.env` and start again. For local development with `docker-compose.dev.yml`, run
`docker compose -p hirelane-dev -f docker-compose.dev.yml up -d` and start the backend with
`HIREPERCH_DB_URL=jdbc:postgresql://localhost:5432/hirelane`, `HIREPERCH_DB_USER=hirelane` and
`HIREPERCH_DB_PASSWORD=hirelane`.

## Browser extension

The Chrome extension (Manifest V3) does two things:

- **Save to HirePerch** reads the job posting on the open tab (role, company, location, description)
  and adds it to your board. Saving the same posting twice does nothing. It reads schema.org
  JSON-LD on any site and has dedicated parsers for LinkedIn and Kariyer.net.
- **Fill this form** fills the application form on the open tab, as described
  [above](#fill-application-forms).

You don't have to open the popup for either. Press **Alt+Shift+S** to save the posting on the
open tab (HirePerch confirms in a small notice on the page), **Alt+Shift+F** to fill a form, or
right-click the page and choose *Save this job to HirePerch*. Change the shortcuts at
`chrome://extensions/shortcuts`. To keep the icon in view, pin HirePerch from the puzzle piece
menu in the toolbar.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/02-capture.svg" />
  <img src="docs/readme/hireperch/en/02-capture.svg" alt="On a Northwind Labs job posting, the extension shows the role, company and location, and Save to HirePerch adds it to your board." width="100%" />
</picture>

<details>
<summary>Screenshot: the extension popup</summary>

<img src="docs/screenshots/extension-popup.png" alt="Extension popup with the posting's role, company, location and link, a Save to HirePerch button and a Fill this form button" width="300">

</details>

Install it from source:

```bash
cd extension && npm ci && npm run build
```

In Chrome open `chrome://extensions`, turn on **Developer mode**, choose **Load unpacked** and select
`extension/dist`.

To connect it, open **Settings** in HirePerch and click **Connect the extension**. In the extension,
enter the address you open HirePerch at (for example `localhost:3000`) and the 6-digit code. The
code works once and expires after 10 minutes, so you never type your password into the extension;
signing in with email and password is still there if you prefer.

The extension reads a page only when you click one of its buttons, and talks only to your HirePerch
server. It asks for no access to other websites: your server accepts it through CORS. See the
[privacy policy](docs/PRIVACY.md).

## AI

AI is off until you pick a provider. HirePerch uses it for three things:

| Feature | What it does |
| --- | --- |
| Résumé match | Scores a résumé against a posting (0–100), lists matched and missing skills and up to three suggestions that never invent experience. Results are cached per résumé, posting and model. |
| Profile import | Drafts your profile from your résumé. Only empty fields are filled, and nothing is saved until you press Save. |
| Form answers | Writes answers to open questions on an application form, one question at a time, in the question's language or the one you choose in your profile. |

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/04-match.svg" />
  <img src="docs/readme/hireperch/en/04-match.svg" alt="Example résumé match for a Backend Engineer (Java) role at Kestrel Pay: 70 out of 100, with matched skills and Kafka missing from the résumé." width="100%" />
</picture>

The score and skills above are an example; real results depend on your résumé, the posting and the
model.

Choose a provider in `.env`:

```bash
HIREPERCH_AI_PROVIDER=ollama            # local: nothing leaves your machine
HIREPERCH_AI_MODEL=qwen2.5:3b           # optional, default llama3.1:8b

HIREPERCH_AI_PROVIDER=google-genai      # or a hosted model: postings, résumé text and answers are sent to it
GEMINI_API_KEY=...
HIREPERCH_AI_PROVIDER=openai
OPENAI_API_KEY=...
```

For local models, `qwen2.5:3b` (about 2 GB) runs on a laptop GPU and answers a form question in a
few seconds. `llama3.1:8b` (about 5 GB) writes better answers if you have the memory. Whatever the
model, read its answers before you submit.

Model output is never trusted as is. Scores are clamped, lists are cleaned, option answers must match
the form's choices, answers that name a technology or a number found in none of your sources are
flagged or dropped, and an answer that presents the company you are applying to as a past employer
is retried, then flagged.

## Tech stack

<p>
  <img src="https://skillicons.dev/icons?i=java,spring,gradle,postgres,react,ts,vite,tailwind,docker,githubactions&perline=10" alt="Java, Spring, Gradle, PostgreSQL, React, TypeScript, Vite, Tailwind CSS, Docker, GitHub Actions">
</p>

| Layer | Tech |
| --- | --- |
| Backend | Java 21, Spring Boot 4.1, Spring Security (JWT), Spring Data JPA, Flyway, PostgreSQL 16 |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS 4, TanStack Query, react-i18next |
| AI | Spring AI 2.1 with Ollama, Google Gemini or OpenAI; Apache PDFBox for résumé text |
| Extension | Chrome Manifest V3, TypeScript, no runtime dependencies |
| Tests | JUnit 5, Testcontainers, Vitest, Testing Library |
| Delivery | Docker images for amd64 and arm64, GitHub Actions, CodeQL |

```mermaid
flowchart LR
  ext["Browser extension"] -->|"save posting, fill form"| api
  web["Web app (React)"] --> api["API (Spring Boot)"]
  api --> db[("PostgreSQL")]
  api --> files[("Résumé PDFs")]
  api -.->|"optional"| ai["Ollama, Gemini or OpenAI"]
```

More detail in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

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

See [CONTRIBUTING.md](CONTRIBUTING.md), including how to add a parser for a new job site.

## API

All endpoints live under `/api/v1`. Errors use [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457).
The OpenAPI document is served at `/api/v1/openapi`, Swagger UI at `/api/docs`.

<details>
<summary>Endpoints</summary>

| Method | Path | Description |
| --- | --- | --- |
| POST | `/auth/register` | Create an account, returns tokens |
| POST | `/auth/login` | Returns an access token (15 min) and refresh token (14 days) |
| POST | `/auth/refresh` | Rotates the refresh token |
| POST | `/auth/logout` | Revokes the refresh token |
| GET | `/me` | Current user and settings |
| PATCH | `/me/settings` | Update name, language, reminders, AI provider |
| GET | `/applications` | Filter (`status`, `source`, `q`), sort and page applications |
| GET | `/applications/board` | All applications ordered by column and position |
| POST | `/applications` | Create; the company is matched by name or created |
| GET | `/applications/{id}` | One application |
| PATCH | `/applications/{id}` | Partial update |
| PATCH | `/applications/{id}/move` | Move to a status column and index (kanban drag and drop) |
| DELETE | `/applications/{id}` | Delete with its timeline |
| GET | `/applications/{id}/events` | Timeline, newest first |
| POST | `/applications/{id}/notes` | Add a note to the timeline |
| GET | `/companies?q=` | Company autocomplete |
| GET | `/resumes` | Résumés with usage counts |
| POST | `/resumes` | Upload a PDF (multipart `file`, max 5 MB) |
| GET | `/resumes/{id}/file` | Download the PDF |
| PATCH | `/resumes/{id}` | Rename or make default |
| DELETE | `/resumes/{id}` | Delete (applications keep their history) |
| GET | `/profile` | Your autofill profile |
| PUT | `/profile` | Replace the profile |
| POST | `/profile/import` | Draft a profile from a résumé with the AI (not saved) |
| GET | `/answers` | Your answer bank |
| POST | `/answers` | Add an answer (up to 30) |
| PUT | `/answers/{id}` | Edit an answer |
| DELETE | `/answers/{id}` | Delete an answer |
| POST | `/autofill/answers` | Answers to a form's open questions, written for one posting |
| GET | `/ai/status` | Whether AI is on, which provider and model |
| POST | `/applications/{id}/match` | Résumé vs. posting match (cached) |
| GET | `/applications/{id}/match/latest` | Last result, or 204 |
| POST | `/extension/pairing-codes` | A one-time code that connects the extension (10 minutes) |
| POST | `/extension/pair` | Used by the extension: trade a code for tokens |
| POST | `/capture` | Used by the extension: save a posting, never twice |
| GET | `/stats/overview?days=` | Sent, response rate, interviews, offers, median days to reply |
| GET | `/stats/sources?days=` | Response rate per source |
| GET | `/stats/activity?weeks=` | Applications sent per week |
| GET | `/reminders` | Follow-ups due now |
| PATCH | `/reminders/{id}` | Mark done or dismiss |
| POST | `/reminders/{id}/snooze` | Postpone by 1–30 days |

</details>

## Security notes

- Passwords are hashed with BCrypt (cost 12).
- Refresh tokens are stored as SHA-256 hashes and rotated on every use. Reusing an old refresh token revokes every session of that user.
- Login responses are identical for unknown emails and wrong passwords.
- Extension connection codes are stored as SHA-256 hashes, work once, expire after 10 minutes, are replaced by the next code and are rate limited per address.
- Every query is scoped to the signed-in user. Another user's application id behaves exactly like a missing one (404), which integration tests check for every endpoint.
- Board moves run under a per-user PostgreSQL advisory lock, so two tabs dragging at once cannot corrupt card order.
- Uploads are checked by content (PDF signature), not by name or declared type, capped at 5 MB, and stored under generated names.
- Login, registration, AI matching and form answers are rate limited.
- Names, contact details, address, birth date and links from your profile are never sent to an AI provider.

Found a vulnerability? See [SECURITY.md](SECURITY.md).

## License

[MIT](LICENSE)

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/en/still/11-ticket.svg" />
  <img src="docs/readme/hireperch/en/11-ticket.svg" alt="HirePerch: self-hosted, optional local AI, MIT licensed. Next stop: offer." width="100%" />
</picture>
