# Good first issues to open at launch

Each is small, self-contained and has a clear "done". Label them `good first issue`.

1. **Parser: Techcareer.net.** Add `extension/src/content/parsers/techcareer.ts` with a fixture test.
2. **Parser: Youthall.** Same as above for youthall.com.
3. **Parser: Indeed.** Same as above; keep only the `jk` parameter in the saved URL.
4. **Parser: Glassdoor.** Same as above.
5. **i18n: German translation.** Copy `frontend/src/i18n/en.json` to `de.json` and register it.
6. **Keyword dictionary: more technologies.** Extend `KeywordExtractor` (for example Svelte,
   Elixir, Snowflake, dbt) with tests for false positives.
7. **Board: column count badges for filtered views.** Show "3 of 9" when the search filters a column.
8. **Table: CSV export.** `GET /applications/export` plus an "Export CSV" button on the table view.
9. **Drawer: copy job link button** next to "Open job posting".
10. **Settings: change password** endpoint and form, revoking other sessions.
11. **Dark mode tokens.** Add a dark set of the CSS variables in `index.css` (no gradients).
12. **Accessibility: announce board moves** in Turkish through dnd-kit's `announcements` prop.
