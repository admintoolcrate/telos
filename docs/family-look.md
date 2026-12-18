# The ToolCrate family look

Stagira, Lyceum, Telos, Kairos and Galene are one family: quiet, private, exact tools. This
page is the same in all five repositories. Its one source is the `admintoolcrate/toolcrate-family`
repository: change it there and sync (that repo's README), never in an app's copy. The look is
"precise and quiet" (toolcrate-family's `design/precise-and-quiet.md` records why and the rollout):
one modern sans, figures in mono, small corners, progress drawn as tally ticks. On top of that each
app has a few things of its own ("Each app's own", below; `design/identities.md` records why).

## Colour: black and white, with a quiet accent you can change

Every app is black on white or white on true black, with one quiet accent. Each app offers the
same few calm accent themes and starts on its own home accent ("Each app's own"); the person can
change it. Mono, Stagira's, is the ink itself. No red, orange, yellow or gold anywhere.

| Token | Light | Dark | Use |
|---|---|---|---|
| page | `#FFFFFF` | `#000000` | background, surface |
| card | `#F7F7F7` | `#0E0E0E` | cards, sheets |
| raised | `#F0F0F0` | `#171717` | pressed, selected containers |
| high | `#F3F3F3` | `#121212` | surfaceContainerHigh |
| ink | `#111111` | `#EDEDED` | text, marks |
| ink-soft | `#3C3C3C` | `#C4C4C4` | body text on the websites |
| muted | `#6E6E6E` | `#8E8E8E` | secondary text |
| line | `#D0D0D0` | `#363636` | a card's outline |
| outline | `#8E8E8E` | `#636363` | the edge of a field, a chip, a choice or a secondary button (3:1 against the page) |
| hairline | `#EAEAEA` | `#1C1C1C` | dividers |
| off | `#EBEBEB` | `#1E1E1E` | the empty ticks of a tick bar, an empty progress bar |
| accent | from the theme | from the theme | the main button, the adding button, the chosen tab, switches that are on, filled ticks, a milestone |
| tint | accent at 10 % on page | accent at 16 % on page | soft fill for a chosen or kept thing |

The greys are neutral, with no warm or cool cast. Text on the accent is the page colour.
Text passes 4.5:1 against its page and card; `outline` passes 3:1, the minimum for the edge of
something you can press or type into. `line` and `hairline` only divide and group, so they stay soft.

### Accent themes

| Theme | Accent by day | Accent at night | Tint by day | Tint at night |
|---|---|---|---|---|
| Mono | `#111111` | `#EDEDED` | `#E7E7E7` | `#262626` |
| Slate | `#3D5A73` | `#9FB3C6` | `#ECEEF1` | `#191D20` |
| Sage | `#4C6A55` | `#A5BFAB` | `#EDF0EE` | `#1A1F1B` |
| Dusk | `#5A5675` | `#B4B0CC` | `#EEEEF1` | `#1D1C21` |
| Tide | `#2E6A6C` | `#8EC3C2` | `#EAF0F0` | `#171F1F` |

- The same five themes, with the same names, in every app. Every accent passes 6:1 against its
  page. A new theme is added here first, and must be as quiet: muted, no warm hues.
- Text stays ink. The accent is for things you can press or have chosen, and for a rare
  highlight; never for whole backgrounds, headings or body text.
- Material roles: primary = accent, onPrimary = page, secondary = ink, secondaryContainer = tint,
  tertiary = accent, outline = outline, outlineVariant = hairline, surfaceContainerLow = card.
  So fields, chips and outlined buttons take `outline` for their border; a choice swatch drawn by
  hand takes it too.
- **No alarm red.** Errors and warnings are said in words, in ink.
- Dark mode is true black, with an off-white ink that doesn't glare.
- The apps' old cover colours (each app's cloth and foil) are no longer used on screen, on the
  Play graphics or on the websites.

## Type: Geist, with Geist Mono for figures

One family for everything: **Geist**, with **Geist Mono** for figures and short metadata. Both are
under the SIL Open Font License and bundled with each app and site, so nothing is fetched from the
network. Apps keep the variable fonts in `res/font` as `geist.ttf` and `geist_mono.ttf`; the sites
use `docs/assets/fonts/geist.woff2` and `geist-mono.woff2`. Source: the `geist` package on npm
(`Geist-Variable` and `GeistMono-Variable`), licence in `geist-OFL.txt`. EB Garamond and Inter are
retired.

| Role | Font | Size / line (sp) | Weight | Tracking |
|---|---|---|---|---|
| Screen title (`displaySmall`) | Geist | 36 / 36 | 600 | −0.035 em |
| Headline (`headline*`) | Geist | 28 / 32, 24 / 28 | 600 | −0.025 em |
| Title (`title*`) | Geist | 16 / 22 | 500 | −0.01 em |
| Body (`body*`) | Geist | 16 / 24, 14 / 20 | 400 | 0 |
| Label (`label*`) | Geist | 13 / 18 | 500 | 0 |
| Big figure (counts, timers) | Geist Mono | 30–64 | 500 | −0.04 em |
| Meta (dates, "11 of 75 days", versions) | Geist Mono | 12 / 16 | 400 | 0 |
| Passage (a quotation, a prompt) | Geist | 20 / 28 | 300 | −0.01 em |

- Figures are always tabular (`tnum`), so counts don't jump when they change.
- Meta in mono is lower case and short: "sat 14 nov", "milestone today". It never stands in for a
  heading.
- Display sizes scale with the system font size only up to 1.25x; body text scales fully.
- Widgets can't load fonts, so they use the system sans with tabular figures.
- Lyceum may set long journal entries at 17 / 27 if 16 / 24 reads too tightly. That is the only
  per-app type exception.

## Shape and space

- Corners: 4 dp for chips and ticks, 10 dp for buttons and fields, 14 dp for cards and panels,
  20 dp for sheets and dialogs. Material `Shapes(4, 8, 10, 14, 20)`. Buttons are not pills.
- Spacing in 4 dp steps; 20 dp page margins on phones.
- Rows are divided by hairlines. A card (14 dp, the `card` colour or a 1 dp `line` outline, never
  both) is used only where it groups several rows, never one card per item.
- No shadows and no tonal elevation.

## The header and the opening

- **Header:** each first page (Stagira's goals, Lyceum's Today, Telos's Today, Kairos's and
  Galene's home) starts with a header row: the mark at 18 dp in ink, the name in Geist 600 15 sp,
  and a mono meta (a date or a state) or the page's actions on the right. Below it is the screen
  title. `AppHeader` in each app (it replaces the old `CoverBand`).
- **Cover on opening:** if it is on (Appearance), a full screen of true black for 1.4 s when the
  app is started from the launcher: the mark and name in white, the tagline in Geist and
  "ToolCrate" in mono meta. A tap lifts it; it never shows for a widget, shortcut, notification
  or rotation. Off by default in every app, so the app opens straight to its page; a person can
  turn it on. Kairos never shows it in its panic screens, where nothing may stand between a person
  and help.
- There is no cloth, cover colour or woven texture anywhere.

## Tally ticks, not accent lines

- **Progress** is a row of ticks: 25 segments, 3 dp apart, 10 dp tall (8 px on the web), 1 dp
  corners. Filled ticks are the accent; the rest are `off`. Progress with no natural count (a
  timer, a download) is a 4 dp bar in the same colours. `TickBar` in each app.
- **A passage** (a prompt, a quotation, a goal's reason) keeps a 2 dp accent line down its left
  side, 14 dp from the text. `PassageLine`.
- The chosen tab, a focused field and a switch that is on are the accent.
- No rule under a screen title and none above a section's name: the title's size and weight carry
  it. Dividers between items stay neutral hairlines.
- Galene and Kairos have little to count. Kairos's ticks appear only where there is progress
  (its breathing rounds); Galene shows none: its sleep timer is a mono figure in the header.

## Components

- **Buttons:** primary is filled with the accent, text in `onPrimary`, 48 dp tall, 10 dp corners,
  Geist 500 15 sp. Secondary is a 1 dp `outline` border with ink text. One primary per screen.
- **Adding:** a full-width primary button at the foot of a list ("New goal") instead of a floating
  button where the screen has room; otherwise a 56 dp square button with 14 dp corners.
- **Navigation bar:** labels in Geist 500 13 sp under a line icon. The chosen item is ink with a
  2 dp accent bar under its label; the others are muted. No pill indicator.
- **List row:** title on the left, mono meta under it, a mono figure on the right, and a tick bar
  across the foot if the item has progress. A hairline below.
- **Chips:** 4 dp corners, 1 dp `outline` border; when chosen, the tint fill with ink text.
- **Icons:** line icons at 1.5 dp stroke, never filled, always beside a word.

## Interaction hierarchy and progressive disclosure

Keep the precise-and-quiet visual language, but make frequent tasks faster rather than adding
decoration. These rules apply to all five apps and to their websites where the same interaction
exists; each app retains its own signature and primary task.

- Put the primary task and its most frequent adjustments first. Secondary choices, long
  explanations, preferences and infrequent editing follow. Do not make a person scroll through
  an entire catalogue to reach a frequent control.
- Keep a necessary ongoing action within reach when browsing long content (for example pause,
  stop or finish an active session). Use one clearly labelled primary action; do not duplicate
  it in several places or introduce a fixed bar on a screen without an ongoing task. If fixed
  controls are justified, reserve their space, respect safe areas and keep the content scrollable.
- Disclose infrequent or advanced controls using a labelled row or button with a visible summary
  of the current value and an accessible expanded/collapsed state. Keep essential controls and
  consequential states visible; never hide an active mute, timer, error or destructive action
  behind an unlabelled gesture. Preserve the person's values when a section is closed.
- For longer catalogues, use compact, wrapping filters or clearly labelled sections where they
  reduce scrolling; retain an All option and visible selection. Do not add a filter to a short
  list just for consistency. Long press and drag may be useful shortcuts, never the sole way
  to perform a common action.
- Compact cards describe what they do in a few words. Prefer text labels to unexplained icons.
  Controls must remain distinct and have a minimum 48 dp touch target (44 CSS px on web);
  avoid nesting clickable actions inside one another. Selection, disabled state and status must
  be understandable without relying on colour alone. Keep descriptions readable at 2x font size.
- Review actual screens after visual changes: light, dark, compact phone (around 320 dp wide),
  large system font (2x), and the main expanded or error states. For web, also check keyboard
  access, focus, reduced motion and a narrow viewport. Refresh store/website screenshots and
  accessible captions when the depicted screen changes. A passing build is not visual review.

These are interaction principles, not a mandate to add a persistent bar, a filter, or a new
navigation pattern to every screen. Use the smallest change that materially improves the
app's real task.

## Motion

Feedback only, quick and flat: 150 ms standard easing for state changes and 200 ms for screens, no
springs or bounce. A tick bar fills its new ticks once, left to right, when a count changes.
Everything follows the phone's animation setting. Kairos's breathing circle is the one exception:
it is the feature.

## Dark first

Both themes stay, and the app follows the phone until you choose. Dark is designed first: store
screenshots lead with dark, and the Play graphics are dark.

## Icons and store graphics

- Launcher icon: the mark in `#FAFAF8` on ink `#111111`, stroke 3 on the 108-unit canvas, one
  simple idea per app (Stagira: tally, Lyceum: open book, Telos: open ring around a point,
  Kairos: wave in a circle, Galene: a low moon over a level sea line). No accent colour in the
  mark. Monochrome themed icon provided.
- Play icon (512) and feature graphic (1024x500): drawn from the launcher vector by
  `tools/family_graphics.py` (the same script in every repo, from toolcrate-family), on true
  black `#000000`: the mark on the left, the name in Geist 600 `#EDEDED`, the label in Geist Mono
  lower case and the tagline in Geist 400, both `#8A8A8A`. For example:
  `python3 tools/family_graphics.py Stagira "the habit ledger" "Count the days you keep." app/src/main/res/font docs/play-store/graphics app/src/main/res/drawable/ic_launcher_foreground.xml`
  (the font folder holds `geist.ttf` and `geist_mono.ttf`). All five are white on black; the
  script's optional cover-colour arguments are no longer used.
- Store name: `Name – Descriptor` with an en dash (`Stagira – Habit Tracker`).
- Tagline: one short sentence ending in a full stop.

| App | Store name | Label | Tagline |
|---|---|---|---|
| Stagira | Stagira – Habit Tracker | the habit ledger | Count the days you keep. |
| Lyceum | Lyceum – Daily Journal | the daily journal | One quiet page a day. |
| Telos | Telos – Tasks & Goals | the task book | Tasks with a reason. |
| Kairos | Kairos – Calm Tools | the calm kit | Calm tools for hard moments. |
| Galene | Galene – White Noise & Nature | the noise machine | Steady noise for focus and sleep. |

## Plain, not a template

The family should look made by a careful person, not generated. In the apps, the store
graphics and the websites, leave these out:

- Letter-spaced capitals anywhere ("THE DAILY JOURNAL · FOR ANDROID"), the Play graphics
  included, and pulsing or glowing dots. Short metadata in lower-case mono is allowed
  ("stagira · the habit ledger", "sat 14 nov"); it never stands in for a heading.
- Headlines that turn grey or italic halfway through ("One quiet page *a day.*"). Say the
  sentence once, in one colour.
- Rows of check marks ("✓ Free ✓ No ads"), emoji, arrows after links ("Read more →"). (Tally
  ticks for progress are a different thing: see above.)
- Grids of identical cards with an icon on top; cards that lift, glow or tilt on hover.
- Things that float, drift in on scroll, or animate for decoration. Motion is for feedback only
  (Kairos's breathing circle is the exception: it is the feature).
- Gradients, blurred glass, glows, coloured shadows, background video.
- Numbered or Roman-numeralled steps (I, II, III). Steps in order need no numbers.
- Giant decorative quotation marks. A quotation is set in plain inverted commas, “like this”.
- A closing banner that repeats the headline with two buttons.
- Slogans above sections ("Everything you need, nothing you don't"). A heading names the
  section; the text says what is there.

Use instead: a heading, then plain sentences; lists set as a name and a line, divided by
hairlines; numbers in plain figures; one button where one is needed; links as underlined text.

## Settings: the same page in every app

Few choices, the same everywhere. Every app's settings page has the same sections, in this
order, with these names. A section an app has nothing for is left out; the order of the rest
doesn't change. An app's own section (Lyceum's Journal, Telos's Tasks, Kairos's Breathing,
Galene's Sound) goes after Appearance.

1. **Appearance**
   - Theme: `Light · Dark`. Until you choose, the app follows the phone. Dark is true black.
   - Accent: `Mono · Slate · Sage · Dusk · Tide`, each shown as a small swatch beside its name;
     the app's home accent until you choose. See "Accent themes". Widgets follow it.
   - Cover on opening: a switch, off by default. See "The header and the opening".
   - Widget transparency: a slider from 0 % to 100 %, in steps of 10 %, with a small preview
     (apps with widgets). The widget's background is the theme's page colour at that opacity;
     text stays ink.
   - Nothing else: no motion switch. Animations follow the phone's
     animation setting. Where a feature itself vibrates or moves, its switch lives with the
     feature: Stagira's Vibration (Personalise), Kairos's Gentle taps and Still circle (Breathing).
2. **The app's own section(s)**
3. **Reminders**: each one off by default; when on, its time. No count of days in the text.
4. **Privacy**
   - App lock: a PIN, with fingerprint or face if the phone has it.
   - Lock after: `Immediately · 1 minute · 5 minutes`.
   - Hide in recent apps: blanks the app switcher preview and blocks screenshots (always on
     while the app lock is on).
   - Hide widgets while locked: widgets say "Locked" and nothing else. Kairos leaves this out:
     its widget shows only its two buttons, and panic help is never hidden.
   - A short line saying what leaves the phone, in the words under Voice.
5. **Your data**: Export (plain JSON), Import (merges, never deletes), Backup to Google Drive
   (optional; your own Drive, encrypted with your passphrase).
6. **About**: version, What leaves this phone / privacy policy, source code, licences, Support
   us (Ko-fi), and The family (the other four apps, each with its mark and one line).

Rows look the same everywhere: title in `titleMedium`, one line of detail in `bodyMedium` muted,
a switch or the current value on the right, hairlines between groups, section names in
`titleSmall` ink (not letter-spaced capitals). All in Geist; versions in mono meta.

## Widgets and quick ways in

- Every app has at least one home-screen widget, drawn the same way: the theme's page colour at the
  opacity the widget transparency slider leaves, ink text, the accent for its one button at 10 dp
  corners, 14 dp widget corners (or the launcher's own radius on Android 12+), the app's name or
  the widget's subject in the first line, the system sans with tabular figures (widgets can't
  load Geist), no icons standing in for words, tapping it opens the matching screen.
  - Stagira: a goal, your week, your ledger, a passage.
  - Lyceum: today's prompt; tap to write.
  - Telos: today's tasks; add a task.
  - Kairos: urge and panic, two buttons.
  - Galene: the sound or mix that's playing, with play/pause.
- With the app lock on and "Hide widgets while locked" set, a widget shows "Locked" and the app's
  name only. Kairos's panic button is never hidden.
- Widget previews (`previewLayout`/`previewImage`) and descriptions say what the widget does in
  one plain line.

## Each app's own

One language, five identities. Each app keeps everything on this page and adds exactly four things
of its own, and no more: a motif (its only ornament), one signature interaction, a home accent (the
accent it starts on; Appearance still offers all five) and its own website opening. The reasoning
and the full description of each are in toolcrate-family's `design/identities.md`.

| App | Idea | Motif | Signature interaction | Home accent | Site opening |
|---|---|---|---|---|---|
| Galene | The sea line | One horizon line, drawn from the playing sound | Drag the line to tune between noise colours; the sleep timer lowers it and the sound fades with it | Mono | `horizon` |
| Stagira | The ledger | Real tallies struck in fives; names and figures joined by dotted leaders | Hold to strike the day; the fifth stroke crosses the four, with one firm tap | Mono | `ledger` |
| Lyceum | The page and its margin | A margin rule holding the date, word count and week in mono | Keep the page: your words step back, a hairline draws, the passage answers below | Mono, light first | `journal-page` |
| Kairos | Two doors and a breath | Concentric rings around the breathing circle | Eyes-closed breathing: a thumb on the circle, a soft tap at each turn (the pace stays the engine's; never a hold) | Dusk | `breath` |
| Telos | The thread from why to now | A fine accent thread, the ring mark as each knot | Quick add that shows what it understood as you type: day, time, tag, estimate, goal | Slate | `thread` |

- The motif is the only ornament. It never becomes a background, a pattern or decoration that
  moves.
- Type stays Geist and Geist Mono. Each app may lean on one end of the scale for its signature:
  Galene's sound name in Geist 200 at 88 sp, Stagira's single count in Geist Mono at up to 132 sp,
  Lyceum's question in Geist 300 at 28 / 34 and writing at 17 / 27, Kairos's door labels at 36 sp.
- Lyceum leads with light (store screenshots and the site's first impression); the others lead
  with dark. All five still follow the phone until you choose.
- Kairos's copy and safety rules (its CLAUDE.md) win over anything here.

### The website openings

An app's `index.html` puts one of these sections first in `<main>`, in place of `.hero`. Everything
after it (the sections, the footer) stays shared. `site.css` styles them and `site.js` makes them
work, in the browser only: nothing is sent or stored.

- **`horizon` (Galene):** `<section class="opening horizon">` with `.kicker`, `h1` and `.lede`;
  then `<div class="sea">` with `<svg viewBox="0 0 1200 200" preserveAspectRatio="none"
  aria-hidden="true"><path class="sea-body"/><path class="sea-line"/></svg>`; then `<div
  class="sea-floor">` with a `.facts` line. `site.js` draws one smooth, still line of a few long
  swells. The site plays no sound (the owner asked for no samples): the app is where to listen.
- **`ledger` (Stagira):** `<section class="opening ledger">` with `<div class="ledger-count"><span
  class="count">214</span><p class="kicker">…</p></div>`, `<div class="ledger-copy">` (kicker,
  `h1`, `.lede`, `.get` and the facts line), `<div class="year" data-days="214"></div>` and `<p
  class="year-meta"><span>one year in fives</span><span data-of-year></span></p>`. The year is drawn
  as 73 tallies and stays still: no button to strike a day, as the owner preferred the openings
  plain. (`site.js` still adds one on a `#strike` button if a page has one.)
- **`journal-page` (Lyceum):** `<section class="opening journal-page">` with `<aside
  class="margin">` (short mono lines: the app's name, and today's date in `class="margin-today"`)
  and a column holding `h1`, `.lede`, `.get` and the facts line. No field to try: the owner
  preferred the opening plain. (`site.js` still runs a `.try` / `#keep` demo if a page has one.)
- **`breath` (Kairos):** `<section class="opening breath">` starting with `<div
  class="breath-circle" aria-hidden="true"><span class="breath-in">breathe in</span><span
  class="breath-out">breathe out</span></div>`, then kicker, `h1`, `.lede`, `.get` and `<p
  class="disclaimer">` with the self-help line. 4 s in, 6 s out, never a hold; still for anyone
  with reduced motion. It is the one thing on the sites that moves by itself.
- **`thread` (Telos):** `<section class="opening thread">` with `<div class="thread-copy">`
  (kicker, `h1`, `.lede`, `.get`), `<div class="quick-add">` (`<label for="qa">`, `<input
  id="qa" autocomplete="off" value="…">`, `<ul class="chips" aria-live="polite">`, `<p
  class="qa-title">`) and `<ol class="knots">` with four `<li><span class="kicker">why</span><b>…
  </b></li>` (why, goal, next step, today).

## Websites

The five sites share `docs/assets/site.css`, `site.js` and `_layouts/default.html` (and the fonts
and family marks under `docs/assets/`); change them in toolcrate-family and sync, never in one app.
The sites are black and white, with the app's home accent (`accent:` in `_config.yml`: `mono`,
`slate`, `sage`, `dusk` or `tide`; Mono when it isn't set). `cloth` and `foil` no longer colour
them. `play_url`, when set, adds the "Get it on Google Play" button to the header.

- **Page:** true black or white. The header is a 64 px bar with a hairline under it: the mark and
  name, a few links, the light/dark switch and, once the app is on Play, one outlined "Get it on
  Google Play" button. No cloth bar, band or footer.
- **Opening:** each app uses its own (see "Each app's own"). The plain opening, for a site that
  has none yet, is on wide screens a 12-column grid with 80 px side margins and 24 px gutters. On the
  left (7 columns): a mono meta line naming the app (`.kicker`, lower case), the tagline as the
  heading (Geist 600, `clamp(44px, 6.5vw, 80px)`, −0.05 em), two or three sentences, a primary
  button and perhaps an outlined second, and one line of facts. On the right (4 columns): the
  app's screens in a phone drawn as a 1 px `line` outline with 28 px corners.
- **Sections** keep the heading on the left (Geist 600 24 px) and the text on the right, divided
  by hairlines: How it works, a passage from the app (a plain section with a passage line), What
  it does, Privacy, Questions, The family, then the footer.
- **Footer:** three columns on the page colour with a hairline above. The first links a Guide
  when the site has a `/guide/` page (Telos and Galene do). The colophon says "Set in Geist and
  Geist Mono". No closing banner.

## Quotations

Stagira and Lyceum quote the Greek philosophers; any app may, under these rules.

- **Who:** Aristotle and Plato; and, in Lyceum, the Stoic Epictetus, Epicurus (through Diogenes
  Laertius), Cicero, Plutarch, Isocrates and Xenophon. Socrates wrote nothing: quote him only as
  he speaks in Plato's dialogues, and cite the dialogue ("Socrates, in Plato's *Apology* 38a"). Name another speaker
  the same way ("Clinias, in Plato's *Laws* 626e").
- **Which translations:** only public-domain English translations, checked against the Perseus
  Digital Library's TEI text (`PerseusDL/canonical-greekLit` and `canonical-latinLit`, CC BY-SA
  4.0). The year must be the one the Perseus file gives for its own edition:

  | Work | Translator (year) | Perseus file |
  |---|---|---|
  | Aristotle, *Nicomachean Ethics* | H. Rackham (1926) | `tlg0086.tlg010.perseus-eng2.xml` |
  | Aristotle, *Rhetoric* | J. H. Freese (1926) | `tlg0086.tlg038.perseus-eng2.xml` |
  | Plato, *Apology*, *Crito*, *Phaedo*, *Phaedrus* | H. N. Fowler (1914) | `tlg0059.tlg002` / `tlg003` / `tlg004` / `tlg012`, `perseus-eng2` |
  | Plato, *Theaetetus* | H. N. Fowler (1921) | `tlg0059.tlg006.perseus-eng2.xml` |
  | Plato, *Gorgias* | W. R. M. Lamb (1925) | `tlg0059.tlg023.perseus-eng2.xml` |
  | Plato, *Laws* | R. G. Bury (1926) | `tlg0059.tlg034.perseus-eng2.xml` |
  | Plato, *Republic*, Books I–V only | P. Shorey (1930) | `tlg0059.tlg030.perseus-eng2.xml` |
  | Plato, *Philebus* | H. N. Fowler (1925) | `tlg0059.tlg010.perseus-eng2.xml` |
  | Plato, *Symposium*, *Laches*, *Euthydemus* | W. R. M. Lamb (1925, 1924, 1924) | `tlg0059.tlg011` / `tlg019` / `tlg021`, `perseus-eng2` |
  | Epictetus, *Discourses*, *Enchiridion* | G. Long (1890) | `tlg0557.tlg001` / `tlg002`, `perseus-eng3` |
  | Diogenes Laertius, *Lives* X (Epicurus's own words only) | R. D. Hicks (1925) | `tlg0004.tlg001.perseus-eng2.xml` |
  | Cicero, *On Duties* | W. Miller (1913) | `phi0474.phi055.perseus-eng1.xml` (canonical-latinLit) |
  | Cicero, *On Old Age*, *On Friendship* | W. A. Falconer (1923) | `phi0474.phi051` / `phi052`, `perseus-eng2` (canonical-latinLit) |
  | Plutarch, *Moralia* (moral essays, vols. 1–2) | F. C. Babbitt (1927–28) | `tlg0007.tlg067`–`tlg077`, `perseus-eng3` |
  | Plutarch, *Morals* (Anger, Tranquillity, Brotherly Love, Talkativeness) | several hands, rev. W. W. Goodwin (1874) | `tlg0007.tlg095`–`tlg101`, `perseus-eng4` (not `eng3`: Helmbold, 1939) |
  | Isocrates, *To Demonicus*, *To Nicocles*, *Nicocles*, *Antidosis* | G. Norlin (1928) | `tlg0010.tlg007` / `tlg013` / `tlg014` / `tlg019`, `perseus-eng2` |
  | Xenophon, *Memorabilia* | E. C. Marchant (1923) | `tlg0032.tlg002.perseus-eng2.xml` |
  | Xenophon, *Agesilaus* / *Cyropaedia* (narration only) | E. C. Marchant (1925) / W. Miller (1914) | `tlg0032.tlg009` / `tlg007`, `perseus-eng2` |

  Not yet: Rackham's *Politics* and Fyfe's *Poetics* (1932, public domain in the US from 2028),
  Tredennick's *Metaphysics* (1933, from 2029), Shorey's *Republic* VI–X (1935, from 2031).
  Marcus Aurelius and Seneca have no English text on Perseus, so they can't be checked yet.
- **The translator's words.** Every quotation is found in that text at the place it cites: work,
  book and chapter where there are any, and the Bekker page (Aristotle, e.g. 1106b), Stephanus
  section (Plato, e.g. 38a) or the work's own book, chapter and section (Epictetus I.2,
  Isocrates 14), spoken by the speaker it names. No paraphrase; the only changes are the ones
  below.
- **A whole sentence.** Always in inverted commas (“ ”), in the apps, on the sites, in store text
  and READMEs. Each reads as a whole sentence on its own: it starts with a capital and ends with a
  full stop (or the source's own question mark). Leave off a leading connective that points back
  to text the reader can't see ("Similarly", "Hence", "And", "For", "This is why…") and capitalise
  the first word; end early on a full stop rather than trailing "…". Use "…" only for words left
  out in the middle.
- **Attribution** in one quiet line beneath: "Aristotle, Nicomachean Ethics II.1, 1103b,
  tr. H. Rackham" or "Socrates, in Plato's Apology 38a, tr. H. N. Fowler".
- **Checked in CI.** Each app's `tools/verify_quotes.py` downloads the source text and fails the
  build on any quotation that doesn't match, abridged ones included. A new work needs its source
  added there first. (Lyceum's checker also enforces the whole-sentence rules and allows only
  those edits.)
- **Kairos:** no quotations in panic help; its built-in copy rules (CLAUDE.md) apply to any
  quotation it uses.

## Voice

- Plain, warm, second person, short sentences. No exclamation marks.
- No guilt, no pressure, no "you missed", no streak nagging.
- Privacy said simply and the same way everywhere: "No ads, no accounts. Everything stays on
  your phone." Optional backup is "your own Google Drive, encrypted with your passphrase".
- No medical, therapeutic or productivity-miracle claims.
