# Chrome Web Store submission

Submit early: review can take several days.

1. `cd extension && npm ci && npm run build && cd dist && zip -r ../hirelane-extension.zip .`
   (or take the zip from a GitHub release).
2. Developer Dashboard → New item → upload the zip.

## Listing

- **Name:** Hirelane
- **Summary (132 chars max):** Save the job posting you are viewing to your own self-hosted Hirelane tracker in one click.
- **Category:** Productivity
- **Description:**

  Hirelane is a free, open-source job application tracker that runs on your own server.
  This extension saves the job posting you are looking at to your Hirelane board in one click.

  • Reads the posting only when you click the button
  • You review and edit the role, company and location before saving
  • Works on most job boards through schema.org data, with extra support for LinkedIn and Kariyer.net
  • Never saves the same posting twice
  • Talks only to your own Hirelane server

  You need a running Hirelane server: https://github.com/osmanbuildsdev/hirelane

- **Screenshots (1280×800):** the popup on a posting, the saved card on the board.
- **Privacy policy URL:** link to `docs/PRIVACY.md` on GitHub.

## Permission justifications

- `activeTab`: read the posting on the current tab when the user clicks the extension.
- `scripting`: run the reader script in that tab at that moment.
- `storage`: keep the server address and session.
- Optional host permission: reach the Hirelane server address the user enters at sign-in.
- **Single purpose:** save job postings to the user's Hirelane server.
- **Data use:** no data is sold or transferred to third parties; no remote code.
