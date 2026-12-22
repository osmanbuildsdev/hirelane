# Privacy policy: Hirelane browser extension

_Last updated: December 2026_

The Hirelane extension saves job postings to a Hirelane server **that you run or choose**, and
fills job application forms with the profile you keep on that server.
The extension's authors do not operate a server and receive no data.

## What the extension reads

Only when you ask it to, it reads the job posting on the current tab: role title, company,
location, link, description, and any text you selected. You ask by clicking the extension's
button, by choosing "Save this job to Hirelane" in the right-click menu, or by pressing its
keyboard shortcut. It does not read pages in the background, other tabs, or your browsing history.

Only when you click "Fill this form" (or choose it in the right-click menu, or press its
shortcut), it reads the form fields on the current tab (their labels,
names, types and choices) and the posting text on the same page, to decide what to fill. It never
reads password fields and never submits a form: you review the page and submit it yourself.

## What it stores and sends

- It stores your Hirelane server address, email and session tokens in the browser's local
  extension storage. Your password is not stored. When you connect with a code from Hirelane's
  settings, you never type the password into the extension at all.
- When you press "Save to Hirelane" it sends the posting details, after you have reviewed them,
  to your Hirelane server only. With the right-click menu or the keyboard shortcut it sends them
  without the review step, and shows what it saved in a notice on the page.
- When you press "Fill this form" it downloads your profile (and your default résumé, if the form
  asks for one) from your Hirelane server and writes them into the form on the current tab. Open
  questions on the form, with the posting text, are sent to your Hirelane server so it can draft
  answers. Your server's AI step receives no names, contact details, address, birth date or links
  from your profile. If you configured a cloud AI provider on your server, that provider receives
  the questions, the posting, your résumé text and your answer bank.
- Equal-opportunity questions (gender, ethnicity, disability and similar) and consent checkboxes
  are never filled.
- It requests no access to any website. It reads the open tab only through the `activeTab`
  permission, which Chrome grants for that one tab when you click the extension, use its menu
  item or press its shortcut.

No data is sold, shared with third parties, or used for advertising or analytics.
Signing out deletes the stored session. Removing the extension deletes all of its local data.

## Contact

Questions: open an issue at https://github.com/osmanbuildsdev/hirelane/issues.
