# Contributing to HirePerch

Thanks for helping. Small, focused pull requests are easiest to review.

## Local setup

See [README.md](README.md#local-development). In short: PostgreSQL from `docker-compose.dev.yml`,
`./gradlew bootRun` in `backend/`, `npm run dev` in `frontend/`.

## Checks before a pull request

```bash
cd backend   && ./gradlew spotlessApply build        # format, unit + integration tests (Docker)
cd frontend  && npm run lint && npm run typecheck && npm test
cd extension && npm run lint && npm test && npm run build
```

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/):
`feat(board): ...`, `fix(api): ...`, `docs: ...`.

## Add a job site parser (good first issue)

The browser extension reads the open page only when the user clicks it. It tries, in order:

1. schema.org `JobPosting` JSON-LD (works on most job boards),
2. a site parser from `extension/src/content/parsers/`,
3. generic page metadata.

A site parser only needs to fill what JSON-LD misses on that site.

1. Create `extension/src/content/parsers/<site>.ts`:

   ```ts
   import { elementToText, textOf } from '../text'
   import type { JobParser } from '../types'

   export const examplejobs: JobParser = {
     name: 'examplejobs',
     matches: (url) => url.hostname.endsWith('examplejobs.com') && url.pathname.startsWith('/job/'),
     parse(doc) {
       const description = doc.querySelector('.job-description')
       return {
         title: textOf(doc, ['h1.job-title', 'h1']),
         companyName: textOf(doc, ['.employer-name']),
         location: textOf(doc, ['.job-location']),
         description: description ? elementToText(description) : undefined,
       }
     },
   }
   ```

2. Register it in `PARSERS` in `extension/src/content/extract.ts`.
3. Add a test in `extension/src/content/extract.test.ts` with a trimmed copy of the page's HTML
   (remove personal data and tracking scripts). Prefer several fallback selectors: sites change markup.
4. If the site should get its own source label, add it to `Source` in the backend
   (`application/Source.java`), `JobUrls.sourceFor`, and the frontend translations.

## Add a language

Copy `frontend/src/i18n/en.json` to `<lang>.json`, translate the values, and register the language
in `frontend/src/i18n/index.ts`.
