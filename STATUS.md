# Telos: status and next steps

Handoff notes for the next session (9 December 2026). Read `CLAUDE.md` first for the rules; this
file says where things stand. Update it when you finish a piece of work.

## Where the code is

- Repo `admintoolcrate/telos`. Everything up to the Focus redesign is on `main` (PR #6). This
  session's work is on **`claude/ecstatic-pasteur-f6wzwa`**, ahead of `main`
  (quotations, Settings order, store screenshots, clock and lock fixes); it needs a pull request.
- Shared design work happens in other sessions on **`claude/intelligent-bohr-hgyu1x`** (the
  "Visual Style" session). Merge that branch before any UI, widget, store-graphic or website
  work; it has been merged up to `beae6eb`, and `docs/family-look.md` matches it exactly.
- App id `cc.toolcrate.telos`, version 0.1.0, min SDK 26, target 36, Room schema **v2**.
- `./gradlew assembleDebug test` passes: the `:domain` (JUnit 5) and `:app` (Robolectric) suites.
  `python3 tools/verify_quotes.py` passes (it checks Quotes.kt and the website's quotations).
  `./gradlew bundleRelease` built with R8 earlier; release signing reads `keystore.properties` or
  CI secrets (`docs/play-store/RELEASE.md`).
- Build environment: the Android SDK is installed outside the repo (`local.properties`, ignored:
  `sdk.dir=/root/android-sdk`). In a fresh cloud container, `dl.google.com` must be reachable: the
  **toolcrate Android** environment allows it, the Default one doesn't. Install with
  `sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"`.

## What's built

- Today (cover band, Focus with Plan and planned time, Also today, Check back, Earlier), Ahead
  (week strip, day/week), Goals, Notebook (Inbox, Search, Waiting, Later, Weekly review,
  projects, labels, saved views, Completed, Archive, Trash, data, privacy, settings).
- Tasks: projects and subprojects, sections, list and board views, drag to reorder (and across board columns), unlimited
  subtasks, labels, notes, due date and time, recurrence (every X / after completion), reminders
  (at a time or before; snooze; survive reboot, DST and time-zone changes), **Important** (by
  hand or via an active goal), **Focus** (per day), **start dates**, **Waiting** with a
  check-back date, **Later**, **time estimates**, repeat history, cover titles, complete with
  undo, multi-select bulk actions, trash with 30-day restore.
- Quick add parsed on the device: dates, times, recurrence, `#project`, `/section`, `@label`,
  `^Goal`, `!` Important, `*` Focus, `~30m`, `!30m` reminders, with dismissible chips. Also
  from the share sheet, selected text, the quick-settings tile, the launcher shortcut and widgets.
- Saved views with a query language (`today & important`, `due before: +3d`, `waiting`, …).
- Goals: Finish (progress ring, can be achieved) or Ongoing (recent activity); why; target
  date; next step; linked projects; quarterly review; weekly review.
- Widgets (Today list, Add), app lock (biometric/device credential or Argon2id PIN with
  backoff), FLAG_SECURE option, lock-screen-private notifications.
- Data: JSON/CSV export, import (Todoist CSV, plain text, Telos JSON, encrypted backup) with
  preview, passphrase-encrypted backup (Argon2id + AES-256-GCM) to a file or Google Drive
  appDataFolder with merge. Only `backup/NetworkGate.kt` may touch the network.
- Website in `docs/` (telos.toolcrate.cc), Play listing, privacy policy, data-safety answers.

## Done on 9 December

- **Quotations** follow the whole-sentence rule. Goals: Ethics I.1, 1094a, ending on a full stop.
  Quarterly review: Ethics I.7, 1098a ("To be happy takes a complete lifetime; for one swallow
  does not make spring, nor does one fine day."), replacing the Apology fragment. The website's
  band now carries the Goals line; the support page quotes whole sentences (III.5, 1114a).
  `QuotesTest` and `verify_quotes.py` allow only the family's edits.
- **Settings** in the family order: Appearance, Tasks, Reminders, Privacy, Your data, About.
- **Priority colours** `p1`–`p3` removed from `Theme.kt`.
- **Store screenshots** redrawn in the Focus design by `ui/StoreScreenshots` (writes to
  `app/build/store-screenshots/`; copy to `docs/play-store/screenshots/`), alt text updated.
- **No wall-clock reads in `:app`**: screens use `AppViewModel.now()`/`zone()` or `state.today`,
  the notifier and quick add use the injected `TimeSource`.
- **Lock after** offers Immediately, 1 minute and 5 minutes, as the family list does; a stored
  30 minutes reads as 5.
- **Quick add** understands `start mon` and `waiting on Alex until fri`.
- **Morning plan**: an optional notification at a chosen time (Settings, Reminders), only on days
  Focus is still empty; `PlanNudge` in `:domain` decides.
- **Boards**: drag cards within and between columns (with Move up/down/Move to actions).
- **Review before device testing** fixed:
  - a stale reminder's Complete button could complete a repeating task's next occurrence; notes
    are now taken back when their task is completed, trashed or moved, and the morning note once
    Focus is chosen
  - notification taps while the app is open (Plan, the same task twice)
  - capture while locked showing which project names exist
  - the missing "Hide widgets while locked" setting; recent-apps hiding is on with the lock
  - "Immediately" locking on rotation, and being locked out with no PIN and no phone lock
  - goals that couldn't be restored from the trash; projects and goals never purged; a task
    restored from a trashed project now lands in the Inbox
  - a Search focus crash; screens reading the phone's zone directly; typed text lost on rotation
  - `AccessibilityTest` now covers every screen, the board included
- **Old phones**: `LocalDate.ofInstant` (Android 14+) was used in the scheduler, the morning
  note and five screens, so on Android 8–13 they would have crashed. Core library desugaring now
  back-ports `java.time`; lint (warnings as errors) runs in CI and before every commit; the
  `:app` tests run on API 26 and 35. `assembleRelease` (R8) builds cleanly.
- **Deep review of the risky code** (10 December):
  - reminders ringing on time were posted silently, as if missed (and snoozes too); up to 15
    minutes late now counts as on time; a reminder never rings for a moment before it was set
  - an unknown pinned zone or a damaged minute no longer stops every reminder being planned
  - `~0m` was a zero-minute estimate
  - merging was not order-independent on a full tie; a rung reminder now stamps `updatedAt`
  - seeded random tests for quick add, repeat rules and merging
- **Documentation**: the user guide `docs/guide.md` (telos.toolcrate.cc/guide/, linked from the
  home page and README) and `DEVELOPING.md` for working on the code. Both are kept up with every
  change (rule in `CLAUDE.md`).

## Open items, in rough order

1. **`docs/family-look.md`** still says "Telos's priority colours are the one other exception" (under
   colour). Telos has none now. The file is shared by all five apps, so make the change in all five
   or ask the Visual Style session; this repo's session can't reach the others.
2. **Pull request** #8 from `claude/ecstatic-pasteur-f6wzwa` into `main`: review and merge.
3. **Try it on a phone.** Nothing has run on a device yet. Install a release build and check:
   - reminders fire, Complete and Snooze work from the notification, and they survive a reboot
   - the lock screen hides the content
   - both widgets, the tile, the shortcut and sharing a link
   - app lock and FLAG_SECURE
   - TalkBack and 200 % text
   - Plan, Waiting, Later and the weekly review on a real screen
4. **Play internal testing** (`docs/play-store/RELEASE.md`):
   - create an upload key and the CI secrets
   - create the app in Play Console
   - fill in the store listing, data safety and content rating
   - upload the bundle to Internal testing
5. **A "Guide" link in the site footer** needs `_layouts/default.html`, which is shared by all five
   repos; for now the home page and its FAQ link the guide.
6. **Google Drive backup** needs an OAuth client in Google Cloud: Android type, package name,
   and the SHA-1 of the app-signing and upload keys, with the `drive.appdata` scope. Until then,
   backup to a file works and Drive backup shows an error.

## Known limits and ideas (not bugs)

- **The database** isn't encrypted at rest beyond Android's own storage encryption. The "What
  leaves this device" page says so.
- **Capture while locked** files only to the Inbox; `#project`, `/section` and `^goal` stay text,
  so it never shows which names exist.
- **`Task.priority`** stays in the schema as a legacy column. v1 P1/P2 became Important in the
  migration.
