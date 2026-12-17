# Telos: status and next steps

Handoff notes for the next session (15 December 2026). Read `CLAUDE.md` first for the rules; this
file says where things stand. Update it when you finish a piece of work.

## Where the code is

- Repo `admintoolcrate/telos`. Everything below is on `main`; each change is its own branch and
  pull request, merged once CI is green. Merging to main publishes the site. Several sessions
  (Claude and Codex) work in parallel: start from the latest `main` and keep pull requests small.
- **The new family look** landed in #23. Never edit the shared
  files (`docs/family-look.md`, `docs/assets/site.css`, `site.js`, `docs/_layouts/default.html`,
  fonts, family marks, `tools/family_graphics.py`); they arrive by `family/sync` pull requests.
- **No Play release yet**: no uploads, releases or `v*` tags until Jon says so.
- App id `cc.toolcrate.telos`, version 0.1.0, min SDK 26, target 36, Room schema **v2**.
- CI (`.github/workflows/build.yml`) runs the quotation check, `lintDebug test assembleDebug` on
  every push and pull request.
- Build environment: the Android SDK is installed outside the repo (`local.properties`, ignored).
  In a cloud container `dl.google.com` must be reachable (the **toolcrate Android** environment);
  without it neither `:app` nor `:domain` builds (Room's annotations come from Google's Maven), so
  rely on CI.

## What's built

- Today (header, The few, Plan, Everything else, Check back, Earlier), Ahead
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
- Goals: Finish (tally ticks, can be achieved) or Ongoing (recent activity); why; target
  date; next step; linked projects; quarterly review; weekly review.
- Widgets (Today list, Add), app lock (biometric/device credential or Argon2id PIN with
  backoff), FLAG_SECURE option, lock-screen-private notifications.
- Data: JSON/CSV export, import (Todoist CSV, plain text, Telos JSON, encrypted backup) with
  preview, passphrase-encrypted backup (Argon2id + AES-256-GCM) to a file or Google Drive
  appDataFolder with merge. Only `backup/NetworkGate.kt` may touch the network.
- Website in `docs/` (telos.toolcrate.cc), Play listing, privacy policy, data-safety answers.

## Daily planning (#32)

- Today groups Focus tasks under The few. The optional Minutes available field in Plan
  sets a device-local allowance for the current day. The ticks show the estimated share of that
  time. Plan and Today count open Focus tasks only, flag missing estimates and show the amount
  over the allowance. Tasks due outside Focus stay under Everything else.
- The allowance lives in Prefs, outside synced tasks and backups. Focus still uses
  `planFocus` and its existing undo.
- On a phone, check TalkBack while editing the minutes with the keyboard open.
- The website opening is still separate, on `claude/thread-opening` (one commit ahead of main).

## Goal thread (#31)

- Goal detail connects Why, Next step, This week and Today with the Telos ring and accent line.
  It uses the existing next step and task links. This week runs from tomorrow to the end of
  the configured week. Today includes Focus, tasks due today and check-backs. Focus takes
  precedence if a task is due later this week. Open tasks still shows the whole tree.
- With no available step, quick add opens for the goal. The live chips and offline capture
  are unchanged. The guide, homepage feature list and store listing describe the thread.
  The separate website opening stays on `claude/thread-opening` at `fe7f132`.
- Local checks passed with one Gradle worker (326 domain and 230 app tests, debug APK, lint).
  Reviewed light and dark goal renders and checked heading order at 200% in Robolectric.
- On a phone, check TalkBack from Why through Today at 200% text with an empty goal
  and a goal with long task titles. Check that the marks are silent and task actions work.

## Done on 17 December

- **Cover off by default, outlines at 3:1**: the cover on opening is off until chosen, so Telos
  opens straight to Today. A new `outline` grey (`#8E8E8E` by day, `#636363` at night) is the
  Material outline role, so fields, chips, outlined buttons and the accent choices pass 3:1
  contrast; cards keep the soft `line`. `AccentTest` checks text at 4.5:1 and outlines at 3:1.
  Matches the family guide (toolcrate-family#17) and Lyceum.

## Done on 15 December

- **The new family look** (#23): Geist and Geist Mono instead of EB Garamond
  and Inter; mono neutrals and a choice of accent (Settings → Appearance → Accent; Mono until
  chosen; the widgets follow it); the header row on Today instead of the cover band; the cover on
  opening is true black; goals as rows with tally ticks instead of cards with rings; mono meta on
  task rows; no rules under titles; the nav bar's chosen tab has an accent bar under its label;
  store screenshots dark first.

- **Reminders are never lost to notifications being off** (PR #26): a reminder that couldn't be
  shown stays undelivered and arrives, quietly, once notifications are allowed (within a day);
  quick add asks for the notification permission when the text sets a reminder.
- **Undo of a repeating task's completion** restores its reminders' dates and "already rang"
  state (PR #27).

## Done on 14 December

- **Reminders came back after a reboot** (PR #12). The alarms table outlived the system's alarms,
  so after a restart or force stop no future reminder was registered again until its task was
  edited. The first reconcile in each process, the boot/time/zone receiver and the six-hourly
  worker now register every alarm.
- **Quick add** (PR #13): `every day until 1 Dec` ends the repeat; `12/25` reads on a day-first
  phone; `#123` stays in the title.
- **Search** (PR #14): "or", "not", "near" are words, not FTS operators; "don't" is found.
- **Backups** (PR #15): a backup header asking for more than 256 MiB, 10 passes or 8 lanes is
  refused; a damaged Telos export says so instead of importing its JSON as tasks; unknown enum
  values from a newer version fall back to defaults.
- **Unused code removed** (PR #16).
- **Adding tasks with thousands already there** (PR #17): one indexed query for the last sibling's
  order key instead of reading every task, so imports stay quick.
- **Play steps** (`docs/play-store/RELEASE.md`) now open with Jon's part as a short list.
- **Hardening** (#20): a saved view with more than 32 nested brackets is refused with a
  message instead of overflowing the stack; an imported or restored file with out-of-range
  values (a due minute of 5000, the year 40000, an unknown time zone, a broken repeat rule or
  order key) has those values cleared, the rest kept; order keys never throw, whatever their
  neighbours. `##project` in a saved view works out the subprojects once, not once per task.
  `ScaleTest`: every view over 20,000 tasks in about 0.3 s.
- **Reminders read less** (#22): each reconcile, each alarm and the morning Plan check read only the
  tasks that have a reminder, and ask the database whether a Focus is chosen, instead of loading
  every task.

## Earlier (9 and 10 December)

Quotations, Settings order, store screenshots, no wall-clock reads in `:app`, Lock after,
`start` and `waiting on` in quick add, the morning Plan note, board dragging, a review before
device testing, Android 8 to 13 support (desugaring and lint), a deep review of reminders, quick
add and merging, and the user guide and `DEVELOPING.md`. See the git history for details.

## Open items, in rough order

1. **Try it on a phone.** Nothing has run on a device yet. The checklist is step 8 of
   `docs/play-store/RELEASE.md` (reminders after a restart and a zone change, lock screen,
   widgets, tile, sharing, app lock, TalkBack and 200 % text).
2. **Play internal testing**, when Jon decides: "Your part, in short" in
   `docs/play-store/RELEASE.md`.
3. **Google Drive backup** needs the OAuth client (step 7 of RELEASE.md). Until then, backup to a
   file works and Drive backup shows an error.
4. **A "Guide" link in the site footer** needs `_layouts/default.html` (toolcrate-family).
5. **Stale branches** (Jon to delete when convenient; nothing here deletes them):
   - Merged into main, safe to delete: `claude/admiring-tesla-cjy5sl`, `claude/approved-copy`,
     `claude/awesome-keller-2ax1go`, `claude/backup-safety-179728244630239`,
     `claude/desktop-idea-179730473423121`, `claude/ecstatic-pasteur-f6wzwa`,
     `claude/fast-add-17972826014813`, `claude/intelligent-bohr-hgyu1x`,
     `claude/kairos-android-architecture-ap2l0b`, `claude/laughing-davinci-f7bafy`,
     `claude/new-look-telos`, `claude/plainer-site-copy`, `claude/project-thread-mclxph`,
     `claude/quick-add-edges-17972824148430`, `claude/reminders-never-lost-179731947827761`,
     `claude/repo-health-179728253018547`, `claude/search-words-17972824233464`,
     `claude/status-15dec-179731991910539`, `claude/status-and-play-steps-179728263810843`,
     `claude/undo-keeps-reminders-179731954526570`, `codex/daily-plan`, `codex/goal-thread`,
     `docs/specialist-framework`, `family/new-look`.
   - Unmerged, superseded by toolcrate-family (shared-file or README edits): `ccr-b8a48d60-dtjtr9`,
     `claude/exciting-euler-mjnfev`, `claude/lyceum-android-journal-rwvg9x`,
     `claude/zen-goodall-2wl491`.
   - Keep: `family/sync` (the sync tool reuses it) and `claude/thread-opening` (unmerged website
     opening, still under review).

## Ideas, not started

- `ReminderPlanner.LIMIT` is 64 alarms; the soonest are kept and the six-hourly worker tops up.
- **Telos on a desktop (parked, undecided; nothing built).** Seeing and editing tasks on a
  computer, with nothing hosted by Jon and no data collected. Two options:
  1. **Animated QR codes both ways**: the phone shows its data as moving QR codes for a webcam on
     the website, and reads the desktop's changes back the same way. No network at all; the app
     needs camera permission.
  2. **The website reads the existing encrypted Drive backup** from the person's own Google Drive,
     with the key handed over by a QR code. No new network access in the app, but the website
     starts using the network (Google sign-in and Drive).

## Known limits (not bugs)

- **The database** isn't encrypted at rest beyond Android's own storage encryption. The "What
  leaves this device" page says so.
- **Capture while locked** files only to the Inbox; `#project`, `/section` and `^goal` stay text,
  so it never shows which names exist.
- **`Task.priority`** stays in the schema as a legacy column. v1 P1/P2 became Important in the
  migration.
