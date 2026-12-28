# Security Policy

## Supported versions

Security fixes go into the latest release. Upgrade with `docker compose pull && docker compose up -d`.

## Reporting a vulnerability

Please **do not open a public issue**. Use
[GitHub private vulnerability reporting](https://github.com/osmanbuildsdev/hireperch/security/advisories/new)
with steps to reproduce and the affected version. You will get a reply within 7 days, and a fix or
a plan within 30 days for confirmed issues. Reporters are credited in the release notes unless
they prefer not to be.

## Scope

In scope: the API, the web app, the browser extension and the published Docker images.
Especially welcome: ways to read or change another user's data, authentication or token bugs,
file upload issues, and ways to make the extension read pages without the user clicking.

## Deployment advice

- Set `HIREPERCH_JWT_SECRET` to a random value (`openssl rand -base64 48`). The server logs a
  warning when it runs with the development secret.
- Put HirePerch behind HTTPS (a reverse proxy such as Caddy or Traefik) before exposing it beyond
  your own machine.
- Never set `HIREPERCH_DEMO=true` on a server with real data.
- With a hosted AI provider, résumé and posting text is sent to that provider when you run a
  match. Use Ollama to keep everything local.
