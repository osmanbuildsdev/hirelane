# Chrome Web Store submission

Submit early: review can take several days.

1. `cd extension && npm ci && npm run build && cd dist && zip -r ../hireperch-extension.zip .`
   (or take the zip from a GitHub release).
2. Developer Dashboard → New item → upload the zip.

## Listing

- **Name:** HirePerch
- **Summary (132 chars max):** Save the job posting you are viewing to your own self-hosted HirePerch tracker in one click.
- **Category:** Productivity
- **Description:**

  HirePerch is a free, open-source job application tracker that runs on your own server.
  This extension saves the job posting you are looking at to your HirePerch board in one click.

  • Reads the posting only when you click the button
  • You review and edit the role, company and location before saving
  • Works on most job boards through schema.org data, with extra support for LinkedIn and Kariyer.net
  • Never saves the same posting twice
  • Talks only to your own HirePerch server

  You need a running HirePerch server: https://github.com/osmanbuildsdev/hireperch

- **Screenshots (1280×800):** the popup on a posting, the saved card on the board.
- **Privacy policy URL:** link to `docs/PRIVACY.md` on GitHub.

## Permission justifications

- `activeTab`: read the posting on the current tab when the user clicks the extension, and fill
  the application form on that tab when the user clicks "Fill this form". The right-click menu
  items and keyboard shortcuts grant the same one-tab access.
- `contextMenus`: two right-click items, "Save this job to HirePerch" and "Fill this form with
  HirePerch", so users can act without opening the popup.
- `scripting`: run the reader script in that tab at that moment.
- `storage`: keep the server address and session.
- No host permissions: the HirePerch server allows the extension through CORS.
- Background service worker: finishes filling a form after the popup closes (writing answers can
  take a while with a local model). It runs only in response to the user's click.
- **Single purpose:** track job applications with the user's HirePerch server: save postings and
  fill application forms from the user's own profile there.
- **Data use:** no data is sold or transferred to third parties; no remote code.
