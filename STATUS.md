# Telos: status and next steps

Handoff notes for the next session (8 December 2026). Read `CLAUDE.md` first for the rules; this
file says where things stand. Update it when you finish a piece of work.

## Where the code is

- Repo `admintoolcrate/telos`, working branch **`claude/laughing-davinci-f7bafy`**, pushed and
  up to date. It is ahead of `main` (the earlier work went in as PR #1); the Focus redesign and
  the design-language merges are **not on `main` yet** and need a new pull request.
- Shared design work happens in other sessions on **`claude/intelligent-bohr-hgyu1x`** (the
  "Visual Style" session). Merge that branch before any UI, widget, store-graphic or website
  work; it has been merged up to `beae6eb`.
- App id `cc.toolcrate.telos`, version 0.1.0, min SDK 26, target 36, Room schema **v2**.
- `./gradlew assembleDebug test` passes: 267 `:domain` tests, 62 `:app` (Robolectric) tests.
  `python3 tools/verify_quotes.py` passes. `./gradlew bundleRelease` built with R8 earlier;
  release signing reads `keystore.properties` or CI secrets (`docs/play-store/RELEASE.md`).
- Build environment: the Android SDK is installed outside the repo (`local.properties`, ignored).
  Gradle uses Google's Maven Central mirror because Central rate-limits shared hosts.

## What's built

- Today (cover band, Focus with Plan and planned time, Also today, Check back, Earlier), Ahead
  (week strip, day/week), Goals, Notebook (Inbox, Search, Waiting, Later, Weekly review,
  projects, labels, saved views, Completed, Archive, Trash, data, privacy, settings).
- Tasks: projects and subprojects, sections, list and board views, drag to reorder, unlimited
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

## Open items, in rough order

1. **Quotations break the new shared rule** (`docs/family-look.md` → Quotations, merged in
   `beae6eb`): every quotation must read as a whole sentence in inverted commas, starting with a
   capital and ending with a full stop, with no trailing "…".
   - The Goals passage (Aristotle, *Nicomachean Ethics* I.1, 1094a) can simply end on a full
     stop.
   - The review passage (Apology 38a, "the unexamined life is not worth living") is the middle
     of a sentence. Choose another verified whole sentence, or drop it.
   - Then update `Quotes.kt`, `QuotesTest` and `tools/verify_quotes.py`. Lyceum's checker also
     enforces the whole-sentence rules and is a model to follow.
2. **Settings section order** must be Appearance, the app's own, Reminders, Privacy, Your data,
   About. Telos has "Notifications" (rename it to Reminders) and keeps the data links under
   Privacy (move them to a Your data section).
3. **Leftover priority colours.** `p1`/`p2`/`p3` in `ui/theme/Theme.kt` are unused: remove them.
   `docs/family-look.md` still names "Telos's priority colours" as an exception. That file is
   shared by all five apps, so the change has to be made in all five (or asked of the Visual Style
   session).
4. **Store screenshots** still show the old priority design. The Visual Style session planned to
   redraw them. Afterwards, update the alt text in `docs/index.html` (it still says "with
   priorities").
5. **Try it on a phone.** Nothing has run on a device yet. Install a release build and check:
   - reminders fire, Complete and Snooze work from the notification, and they survive a reboot
   - the lock screen hides the content
   - both widgets, the tile, the shortcut and sharing a link
   - app lock and FLAG_SECURE
   - TalkBack and 200 % text
   - Plan, Waiting, Later and the weekly review on a real screen
6. **Play internal testing** (`docs/play-store/RELEASE.md`):
   - create an upload key and the CI secrets
   - create the app in Play Console
   - fill in the store listing, data safety and content rating
   - upload the bundle to Internal testing
7. **Google Drive backup** needs an OAuth client in Google Cloud: Android type, package name,
   and the SHA-1 of the app-signing and upload keys, with the `drive.appdata` scope. Until then,
   backup to a file works and Drive backup shows an error.
8. Open a **pull request** from `claude/laughing-davinci-f7bafy` into `main`.

## Known limits and ideas (not bugs)

- **Board view:** cards move between sections with a menu (and TalkBack actions), not by
  dragging across columns.
- **Quick add:** start dates and Waiting can't be set from it, only on the task screen.
- **Plan** has no morning notification yet.
- **The database** isn't encrypted at rest beyond Android's own storage encryption. The "What
  leaves this device" page says so.
- **Capture while locked** lists only the Inbox as a destination, so project names stay hidden.
- **`Task.priority`** stays in the schema as a legacy column. v1 P1/P2 became Important in the
  migration.
