# Telos: conventions

Telos is a private, offline-first task manager and goal tracker for Android. No accounts, no
servers, no ads, no analytics. Data lives on the device; the only thing that can ever leave it
is the user's own passphrase-encrypted backup, and only after they switch it on.

**Where things stand and what's next: `STATUS.md`.** Update it when you finish a piece of work.

**Documentation is kept up as you go.** A change a person would notice updates the user guide
(`docs/guide.md`, published at /guide/) in the same commit; a change to the architecture, modules,
commands or tests updates `DEVELOPING.md`.

## Design language (ToolCrate family)
- One design language covers this app **and its website**: `docs/family-look.md`, the same file in
  Stagira, Lyceum, Telos, Kairos and Galene. Read it before any UI, widget, store graphic or website
  change.
- **Shared files have one source: `admintoolcrate/toolcrate-family`.** `docs/family-look.md`,
  `docs/assets/site.css`, `site.js`, `docs/_layouts/default.html`, the fonts and family marks under
  `docs/assets/`, and `tools/family_graphics.py` are copied from its `files/`. Change them there and
  run its `tools/sync.py pr`, which opens a pull request in each app; never edit them here.
- In short ("precise and quiet"): black on white, or white on true black, with neutral greys; colour
  only from the accent theme the person picks (Mono, Slate, Sage, Dusk, Tide; Mono until they do).
  Text stays ink. Geist for everything, Geist Mono for figures and short metadata. Small corners
  (4, 10, 14, 20 dp), progress as tally ticks (`TickBar`), an accent line beside a passage
  (`PassageLine`), no rules under titles or above section names. No cloth or cover colour. No
  spaced capitals, gradients, glows, red or exclamation marks.
- Settings and widgets are the same in every app: Theme `Light · Dark` (follows the phone until
  chosen), Accent, Cover on opening, a widget transparency slider (0–100 %), no motion switch, the shared
  section order (Appearance, the app's own, Reminders, Privacy, Your data, About).
- Website: `docs/assets/site.css`, `site.js` and `_layouts/default.html` are shared (from toolcrate-family);
  the sites are black and white (`cloth` and `foil` in `docs/_config.yml` no longer colour them).

## Commands
- `./gradlew assembleDebug lintDebug test` must pass before every commit. (`test` runs the
  `:domain` JUnit 5 suites and the `:app` Robolectric suites on Android 8 and 15, API 26 and 35;
  release unit tests are disabled.) Lint treats warnings as errors: it is what catches an API
  newer than minSdk 26, which the JVM tests can't.
- `java.time` is back-ported by core library desugaring; don't remove it (`LocalDate.ofInstant`
  and friends are Android 14+).
- The Android SDK lives outside the repo; `local.properties` (git-ignored) points at it.
- Room schemas are exported to `app/schemas/` and committed.

## Modules
- `:domain`: pure Kotlin/JVM, no Android imports. Recurrence, quick-add parser, filter
  language, reminder planning, import parsers, codecs, merge, backup crypto. **New logic goes
  here, with tests.**
- `:app`: Room, Hilt, Compose UI (ViewModel + `StateFlow<UiState>`), alarms, WorkManager,
  Glance widgets, capture surfaces, app lock, Drive.

## Data rules
- Every syncable row has `id` (UUIDv7 from `Ids.newId`), `createdAt`, `updatedAt` (epoch ms),
  `deviceId`, and `deletedAt` (tombstone). Bump `updatedAt` on *every* write: merges are
  last-writer-wins per record, ties broken by `deviceId`.
- User deletion sets `trashedAt` (restorable for 30 days); purging scrubs content and sets
  `deletedAt`. Never hard-delete a syncable row.
- Ordering uses fractional string keys (`OrderKeys`), so a reorder writes one row.
- Any schema change bumps the Room version and ships a `Migration` (or `AutoMigration`)
  **and** a migration test in `app/src/test/.../data/MigrationTest.kt`.
- Due times are wall-clock (`LocalDate` + minute of day), floating by default; they turn into
  an `Instant` only when a reminder is scheduled.

## Time
- Never call `LocalDate.now()`, `Instant.now()` or `System.currentTimeMillis()` in logic.
  Take a `java.time.Clock` and a `ZoneId` (injected via Hilt in `:app`).
- Recurrence, parsing and reminders are the riskiest code: every change needs tests across DST
  (spring-forward gap, fall-back overlap), month ends, leap years and time-zone changes.

## Network
- Only `backup/NetworkGate.kt` may open a connection, and only while backup is on.
  `NetworkIsolationTest` fails the build if anything else references `java.net`/`HttpURLConnection`.
- Never fetch a shared URL's page title or favicon.

## Tone and look
- Telos follows the ToolCrate family look shared with Stagira, Lyceum, Kairos and Galene:
  **read `docs/family-look.md`** (the same file in all five repos; change it in toolcrate-family).
  Palette and accents in `ui/theme/Theme.kt` (`paper(dark, accent)`), type in `ui/theme/Type.kt`
  (Geist, Geist Mono for `Meta`), 14 dp cards only where they group rows, 10 dp buttons. Today
  starts with `AppHeader`. Play icon and feature graphic: `tools/family_graphics.py`.
- `ui/RenderTest` draws real screens in light and dark to `app/build/screens/`; look at them
  after UI changes.
- No gamification, streaks, karma or guilt copy. Overdue items sit under a neutral "Earlier"
  heading, in normal ink: never red, never "You missed…".
- No priority levels. A task is **Important** (marked by hand, or serving an active goal): shown
  as a filled point (the accent), a dash otherwise. `Task.priority` is a legacy v1 column, never shown.
- Words are short: **Focus**, **Plan**, **Important**, **Later**, **Waiting**, **Finish** /
  **Ongoing** goals, tabs **Today · Ahead · Goals · Notebook**, **Saved views**. Keep new labels
  to one or two words.
- Quick add: `!` Important, `*` Focus, `~30m` estimate, `^Goal`, `#project`, `@label`,
  `start mon` start date, `waiting on Alex until fri` Waiting with a check-back date.

## Quotations
- Only from `domain/quotes/Quotes.kt`, word for word from a public-domain translation, cited by
  Bekker or Stephanus number. `QuotesTest` checks each against the source in
  `domain/src/test/resources/sources/`; add the source file with any new quotation.
- Credit Socrates through the author who reports him. Shown only while Settings → Quotations is on.

## Compose
- Never write to state during composition (it loops forever). Derive with `remember(key)`, or
  change state in event handlers and effects. `AccessibilityTest` catches this as an idle timeout.
- Feature screens register in `ui/Routes.kt`; task-screen sections in `TaskDetailSlots`.
- Records from `:domain` can't be smart-cast across modules: use `?.let` / local vals.

## Accessibility checklist (every screen)
- Every icon-only control has a `contentDescription`; headings use `Modifier.semantics { heading() }`.
- Swipe and drag gestures have equivalent `customActions` (complete, reschedule, move up/down).
- Layouts survive font scale 2.0 (no fixed heights on text containers).
- Animations check `LocalReduceMotion`.
- `AccessibilityTest` renders the main screens at 1x and 2x text and fails on any clickable node
  without text or a content description; add new screens to it.

## Commits
- One commit per milestone or coherent change, imperative subject ("Add recurrence engine"),
  body explains why. Branch: the one the session names (STATUS.md says which is current).

## Website (telos.toolcrate.cc)
- `docs/` is the public website, served by GitHub Pages from `main` (`docs/CNAME`). It is Jekyll:
  `index.html` (home), `support.html`, `404.html`, the privacy policy and delete-your-data pages,
  all in `_layouts/default.html`; names, links and the family list live in `docs/_config.yml`.
- **Keep it true to the app.** When a change adds, removes or renames something a person would
  notice (a feature, a screen, a setting, what's stored or sent, supported Android versions,
  Play availability), update the home page's features, steps, FAQ or private panel in the same
  change, along with the README, store listing and privacy policy where they say the same thing.
  Internal refactors and fixes need no site change.
- The phone on the home page shows `docs/play-store/screenshots/` directly; when you redraw the
  store screenshots, check each slide's alt text and caption (`data-name`, `data-desc`) still fits,
  and add or drop a slide (and its dot) if the set changes.
- Follow the family look and voice (docs/family-look.md; no gamification or guilt copy). Quote only built-in copy or
  verified passages (Lyceum's `quotes/Quotes.kt`, word for word); no claims the app doesn't back up.
- `docs/assets/site.css`, `site.js` and `_layouts/default.html` are the same in Stagira, Lyceum, Telos,
  Kairos and Galene; change them in toolcrate-family and sync. Preview: `cd docs && jekyll build` (or `jekyll serve`), then
  look at the home page in light, dark and at phone width.
