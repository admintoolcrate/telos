# Developing Telos

How the app is built, how the pieces fit, and how to work on it. For what the app does, read the
user guide (`docs/guide.md`, at telos.toolcrate.cc/guide/). For the rules every change follows,
read `CLAUDE.md`; for where things stand, `STATUS.md`. **Keep this file true:** when a change
alters the architecture, a module's job, a build step or a test suite, update it in the same
commit.

## Setting up

- JDK 17, and the Android SDK with `platforms;android-36`, `build-tools;36.0.0` and
  `platform-tools`. Point `local.properties` (git-ignored) at it: `sdk.dir=/path/to/sdk`.
- In a cloud session the SDK isn't preinstalled and `dl.google.com` must be reachable (the
  "toolcrate Android" environment allows it). Then:

  ```bash
  mkdir -p ~/android-sdk/cmdline-tools && cd ~/android-sdk
  # the current "command line tools only" zip from developer.android.com/studio
  curl -sSfLO https://dl.google.com/android/repository/commandlinetools-linux-<build>_latest.zip
  unzip -q commandlinetools-linux-*.zip -d tmp && mv tmp/cmdline-tools cmdline-tools/latest
  yes | cmdline-tools/latest/bin/sdkmanager --sdk_root=$PWD "platforms;android-36" "build-tools;36.0.0" "platform-tools"
  ```

- Gradle uses Google's mirror of Maven Central (Central rate-limits shared hosts).

## Everyday commands

| Command | What it does |
|---|---|
| `./gradlew assembleDebug lintDebug test` | Builds the app, lints it and runs every unit test. Must pass before each commit. |
| `./gradlew assembleRelease` | The shrunk (R8) release APK, unsigned without a key: checks nothing breaks when minified. |
| `./gradlew :domain:test` | The pure-Kotlin suites only (fast). |
| `./gradlew :app:testDebugUnitTest --tests '*RenderTest*'` | Draws real screens to `app/build/screens/`. |
| `./gradlew :app:testDebugUnitTest --tests '*StoreScreenshots*'` | Draws the Play screenshots to `app/build/store-screenshots/`. |
| `python3 tools/verify_quotes.py` | Checks every quotation (app and website) against the Perseus text. |
| `python3 tools/family_graphics.py` | Redraws the Play icon and feature graphic. |
| `cd docs && jekyll build` (or `jekyll serve`) | Builds (or serves) the website. |
| `./gradlew bundleRelease` | The signed Play bundle; see `docs/play-store/RELEASE.md`. |

CI (`.github/workflows/build.yml`) runs the quotation check, lint, the tests and a debug build on
every push outside `docs/`, and keeps the rendered screens (and, on failure, the lint report) as
artifacts.

### Old phones

minSdk is 26 (Android 8). The JVM tests can't tell when code calls something newer, because the
JVM has every `java.time` method; two things guard it instead:

- **Core library desugaring** (`coreLibraryDesugaring` in `app/build.gradle.kts`) back-ports
  `java.time`, so `LocalDate.ofInstant` (Android 14+) works on Android 8, in `:app` and `:domain`.
- **Lint** (`lintDebug`, warnings are errors) flags any other call above API 26. Suppress one only
  with a version check beside it, or a comment saying why it's safe.

## Modules

### `:domain`: pure Kotlin, no Android

All the logic worth testing lives here, with JUnit 5 tests beside it.

| Package | Job |
|---|---|
| `model` | The records (`Task`, `Project`, `Section`, `Label`, `Goal`, `Reminder`, `Completion`, …), `Snapshot` (everything at once), `OrderKeys` (fractional ordering), drafts. |
| `views` | `Index` over a snapshot: Today, Focus time (selected estimates, missing estimates and available minutes), Ahead, Inbox, Waiting, Later, project groups, due order. `Drop`: where a dragged card lands. |
| `quickadd` | `QuickAddParser`: one line of text to a `ParsedTask`, in passes that claim characters. |
| `recurrence` | `Recurrence` rules (schedule or after completion), their text codec and plain-English description. |
| `reminders` | `ReminderPlanner`: which reminders ring when (snoozes, missed ones, DST). `PlanNudge`: the morning Plan note. |
| `filter` | The saved-view query language (`FilterQuery`). |
| `goals`, `review` | Goal summaries, next steps, linked tasks for this week and today, stalled goals; the weekly and quarterly reviews. |
| `ops` | Completing tasks (repeat history, the next occurrence). |
| `io` | Codecs (JSON, CSV), importers (Todoist, plain text), last-writer-wins `Merge`, `Sanitize` (clears imported values no screen can show). |
| `backup` | The encrypted backup envelope (Argon2id + AES-256-GCM). |
| `security` | PIN hashing and backoff. |
| `time` | `WallTime`: the one place a date and minute become an `Instant`. |
| `quotes` | The few quotations and their sources. |

### `:app`: Android

| Package | Job |
|---|---|
| `data` | Room database (`TelosDatabase`, schema in `app/schemas/`), DAOs, `Repository` (every write, with `updatedAt` and `deviceId` stamped), `GoalRepository`, `Prefs` (DataStore settings), `TimeSource` (the injected clock and zone). |
| `ui` | `AppViewModel` → `StateFlow<AppState>`, `TelosRoot` (tabs and navigation), `Routes.kt` (feature screens), screens, components, theme, quick add. |
| `reminders` | `ReminderScheduler` (keeps AlarmManager in step with the plan; also the morning note), receivers, `Notifier`, the periodic safety-net worker. |
| `widget` | Glance widgets: Today and Add task. |
| `capture` | Share sheet, selected text, the quick settings tile, the launcher shortcut. |
| `security` | App lock (biometric, device credential or PIN) and its screen. |
| `backup` | Export/import (`DataTransfer`), the passphrase vault, Drive backup, `NetworkGate` (the only class that may open a connection). |
| `di` | Hilt modules. |

## How data flows

1. Every write goes through `Repository` (or `GoalRepository`) inside a Room transaction. Rows are
   never hard-deleted: deleting sets `trashedAt`; purging scrubs the content and sets `deletedAt`.
2. `Repository.snapshot` combines the tables into one `Snapshot` flow.
3. `AppViewModel` turns it into `AppState(index, today, settings)`; `today` comes from the
   injected clock and rolls over at midnight.
4. Screens read `AppState` and call the view model or repository for changes. They never read
   the wall clock: use `state.today`, `vm.now()` or `vm.zone()`.
5. `TelosApp` watches the snapshot: each change re-plans alarms (`ReminderScheduler.reconcile`)
   and refreshes widgets. Changes to the morning-note setting re-plan that alarm.

## Time, the riskiest part

Due dates and times are wall-clock (a `LocalDate` and a minute of the day), floating with the
phone's zone unless pinned. They become instants only in `WallTime.toInstant`: a time in a
spring-forward gap moves forward by the gap, and a time in a fall-back overlap uses the earlier
one. Any change to recurrence, parsing, reminders or the morning note needs tests across DST,
month ends, leap years and zone changes.

## Network and privacy

Only `backup/NetworkGate.kt` may open a connection, and only while backup is on.
`NetworkIsolationTest` fails the build if anything else references `java.net` or
`HttpURLConnection`. Shared links are kept as text; nothing fetches a page, a title or an icon.

## Tests

- **`:domain`** (JUnit 5): every parser, planner and rule. The quick-add, recurrence, reminder and
  morning-note suites carry the DST, leap-year and time-zone cases.
  Seeded random tests check what must hold for any input: `QuickAddFuzzTest` (never throws,
  chips match the text), `RecurrencePropertyTest` (occurrences move forward, match the rule,
  completing on time never skips one) and `MergePropertyTest` (merge order doesn't matter,
  merging twice changes nothing), `FilterQueryFuzzTest` (a saved view either parses or says why;
  never crashes, however deeply bracketed) and the `OrderKeys` property test (a key between any
  two neighbours, valid or not). A failure prints the input; add it as a plain test.
  `ScaleTest` builds every view over 20,000 tasks and fails if it takes seconds.
- **`:app`** (Robolectric, JUnit 4), run on Android 8 and 15 (API 26 and 35), with a plain `Application` (see
  `app/src/test/resources/robolectric.properties`) so `TelosApp`'s background work doesn't run
  beside a test. Tests build what they need: `testRepository`, `testAppViewModel`, `FakeTime`.
  - `RepositoryTest`, `MigrationTest` (one test per schema version), `DataTransferTest`,
    `ReminderSchedulerTest` (alarms, notifications, the morning note), `AppLockTest`,
    `CaptureTest`, `QuickAddSaveTest`, `NetworkIsolationTest`.
  - UI: `TodayScreenTest` (including Plan totals, validation and 2× text), `GoalScreensTest` (including goal headings and quick add at 2× text), `FilterEditorTest`, `BoardDragTest` (real drags),
    `AccessibilityTest` (main screens at 1× and 2× text; fails on unlabelled controls and on
    writing state during composition).
  - `RenderTest` and `StoreScreenshots` draw screens and assert nothing: look at the images after
    UI changes.

## Adding things

- **A screen:** register it in `ui/Routes.kt`, add it to `AccessibilityTest`, render it in
  `RenderTest` if it's a main screen, and describe it in the guide.
- **A setting:** a field in `Settings` with its key in `Prefs`, a row in the right section of
  `SettingsScreen` (the family order: Appearance, Tasks, Reminders, Privacy, Your data, About),
  and a line in the guide's Settings list.
- **A schema change:** bump `TelosDatabase.VERSION`, add a `Migration`, commit the exported
  schema, and add a test in `MigrationTest`.
- **A quick-add word or a query word:** in `:domain` with tests, then the tables in the guide.
- **A quotation:** see "Quotations" in `CLAUDE.md`; `verify_quotes.py` must pass.

## Documentation

| File | For | Update when |
|---|---|---|
| `docs/guide.md` | People using Telos (on the website) | Anything a person would notice changes |
| `docs/index.html` | The website's home page | Features, privacy or questions change |
| `README.md` | The repository's front page | The feature list changes |
| `DEVELOPING.md` | People working on Telos | Architecture, modules, commands or tests change |
| `STATUS.md` | The next working session | A piece of work is finished |
| `docs/play-store/*` | Play Console | Store text, data safety or the release steps change |
