# The ToolCrate family look

Stagira, Lyceum, Telos, Kairos and Galene are one family: quiet, private, bookish tools. This
page is the same in all five repositories; change it in all five together. Stagira is the reference
implementation (`ui/Theme.kt`, `ui/ToneTokens.kt`).

## Colour: black and white, and one colour of its own

Every app is black on white or white on true black. What tells the five apart is one colour each,
the accent, taken from the app's cloth on the store graphics and the websites (below).

| Token | Light | Dark | Use |
|---|---|---|---|
| page | `#FFFFFF` | `#000000` | background, surface |
| card | `#F7F7F6` | `#0E0E0D` | cards, sheets |
| raised | `#F0F0EE` | `#171717` | pressed, selected containers |
| high | `#F3F3F2` | `#121212` | surfaceContainerHigh |
| ink | `#111111` | `#EBE8E3` | text, marks |
| muted | `#6E6E6E` | `#8F8C87` | secondary text |
| line | `#CFCFCC` | `#363532` | outlines |
| hairline | `#EAEAE8` | `#1D1C1A` | dividers |
| accent | per app | per app | the main button, the floating button, a chosen chip or tab, switches that are on, progress, links, a milestone |
| tint | accent at 12 % on page | accent at 18 % on page | soft fill for a chosen or kept thing |

The accent is each app's own pair from its cover, a cloth and a foil, and nothing else. By day it
is the cloth, with the foil for text on it; at night it is the foil, softened (mixed a fifth toward
the cloth), with the cloth for text on it.
The soft tint is a foil wash by day (the foil at 35 % on white) and the cloth itself at night.

| App | Cloth | Foil | Tint by day | Accent at night |
|---|---|---|---|---|
| Stagira | `#2C1418` wine | `#DDB46C` gold | `#F3E5CC` | `#B9945B` |
| Lyceum | `#141B30` navy | `#C9D3EA` silver | `#ECF0F8` | `#A5AEC5` |
| Telos | `#1D2414` moss | `#C9D88A` lime | `#ECF1D6` | `#A7B472` |
| Kairos | `#0F2628` teal | `#8FD3D3` aqua | `#D8F0F0` | `#75B0B1` |
| Galene | `#181B21` night | `#E6D3A3` moonlight | `#F6F0DF` | `#BDAE89` |

- Text stays ink. The accent is for things you can press or have chosen, and for a rare
  highlight; never for whole backgrounds, headings or body text. Text on the accent is page.
- Material roles: primary = accent, onPrimary = the other half of the pair (foil by day, cloth at night), secondary = ink, secondaryContainer = tint,
  tertiary = accent, outline = line, outlineVariant = hairline, surfaceContainerLow = card.
- **No alarm red.** Errors and warnings are said in words, in ink. Stagira's wine is a deep
  red-brown cloth used only as its accent. (Telos's priority colours are the one other exception, and
  always come with a text or shape cue.)
- Dark mode is true black, and softer than day: a warm off-white ink and the softened foil, so
  nothing glares.

## The cover

The one place an app is drawn in full colour: its cloth, with a fine diagonal weave (the only
texture), the mark stamped in foil and the name in a pale ink (the foil at 18 % on off-white).
It is the same by day and by night. It is laid edge to edge as a band, never boxed in a card or
put behind the phone, and only in these places:

- **Apps:** a slim band (64 dp) at the top of the first page (Stagira's goals, Lyceum's Today,
  Telos's Today, Kairos's and Galene's home), behind the status bar where the screen allows,
  with the name beside the mark and the page's own actions on the right. `CoverBand` in
  `Cover.kt`, the same file in every app apart from its package and the app's `CoverSpec`.
- **Opening:** if "Cover on opening" is on (Appearance), the full cover fills the screen for
  1.4 s when the app is started from the launcher: the label, the mark, the name, a short foil
  rule, the line and "ToolCrate". A tap lifts it; it never shows for a widget, shortcut,
  notification or rotation. On by default, except in Kairos, where nothing may stand between a
  person and help (and never in its panic screens).
- **Websites:** the slim bar at the top, one full-width band with the page's passage, and the
  footer. The phone sits on the page, framed in the cloth.

## Accent lines

The accent is drawn as lines as well as fills, the same way in light and dark, echoing the short
rule under each name on the covers:

- **Under a screen's title:** a line across the page, 0.75 dp, the accent at 60 %. Where a screen
  has no bar (Kairos's and Galene's home, Stagira's name), a short rule instead: 28 × 1.5 dp.
- **Above a section's name:** a short rule, 20 × 1.5 dp, full accent, 8 dp above the name.
- **Beside a passage** (a prompt, a quotation, a goal's reason): a 2 dp line down its left side,
  14 dp from the text.
- Progress lines, the chosen tab's underline and a focused field's underline are the accent too.
- Dividers between items stay neutral hairlines. Never more than one accent line per element.
  The shared `AccentRule` composable in each app draws them.

## Type

- **EB Garamond** for display moments only: the app name, big figures (counts, timers), quoted
  or reflective passages, and a screen's title (`ScreenTitle`, 30/34 sp, as Stagira's top bars).
  Material `display*` roles.
- **Inter** for everything else: `headline*` Light/Normal, `title*` SemiBold, `body*` Normal,
  `label*` Medium. Inter's weights come from its variable axis.
- Big display type scales with the system font size only up to 1.25x; body text scales fully.

## Shape and space

- Cards: 24 dp corners. Bottom sheets and dialogs: 28 dp. Small tiles: 14 dp. Buttons: Material's
  pill. Other small parts keep Material's defaults (`Shapes(4, 8, 24, 24, 28)`).
- Spacing in 4 dp steps; 24 dp page margins; hairline dividers instead of shadows; no tonal
  elevation.

## Icons and store graphics

- Launcher icon: the mark in `#FAFAF8` on ink `#111111`, stroke 3 on the 108-unit canvas, one
  simple idea per app (Stagira: tally, Lyceum: open book, Telos: open ring around a point,
  Kairos: wave in a circle, Galene: a low moon over a level sea line). No accent colour in the mark. Monochrome themed icon provided.
- Play icon (512) and feature graphic (1024x500): drawn from the launcher vector by
  `tools/family_graphics.py` (the same script in every repo), on `#0F0F0F`: mark on the left,
  name in EB Garamond `#F2F2F0`, a letter-spaced Inter label in grey `#9A9A97`
  ("THE HABIT LEDGER"), then one sentence in Inter, same grey. For example:
  `python3 tools/family_graphics.py Kairos "THE CALM KIT" "Calm tools for hard moments." app/src/main/res/font docs/play-store/graphics app/src/main/res/drawable/ic_launcher_foreground.xml`
- Store name: `Name – Descriptor` with an en dash (`Stagira – Habit Tracker`).
- Tagline: one short sentence ending in a full stop.

| App | Store name | Label | Tagline |
|---|---|---|---|
| Stagira | Stagira – Habit Tracker | THE HABIT LEDGER | Count the days you keep. |
| Lyceum | Lyceum – Daily Journal | THE DAILY JOURNAL | One quiet page a day. |
| Telos | Telos – Tasks & Goals | THE TASK BOOK | Tasks with a reason. |
| Kairos | Kairos – Calm Tools | THE CALM KIT | Calm tools for hard moments. |
| Galene | Galene – Calm Noise | THE NOISE MACHINE | Steady noise for focus and sleep. |

## Plain, not a template

The family should look made by a person who reads books, not generated. In the apps, the store
graphics and the websites, leave these out:

- Small letter-spaced capitals over a heading ("THE DAILY JOURNAL · FOR ANDROID"), and pulsing
  or glowing dots. The one letter-spaced label is the one on the Play graphics.
- Headlines that turn grey or italic halfway through ("One quiet page *a day.*"). Say the
  sentence once, in one colour.
- Rows of ticks ("✓ Free ✓ No ads"), emoji, arrows after links ("Read more →").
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
   - Cover on opening: a switch, on by default (off in Kairos). See "The cover".
   - Widget transparency: a slider from 0 % to 100 %, in steps of 10 %, with a small preview
     (apps with widgets). The widget's background is the theme's page colour at that opacity;
     text stays ink.
   - Nothing else: no accent picker and no motion switch. Animations follow the phone's
     animation setting. Where a feature itself vibrates or moves, its switch lives with the
     feature: Stagira's Vibration (Personalise), Kairos's Gentle taps and Still circle (Breathing).
2. **The app's own section(s)**
3. **Reminders**: each one off by default; when on, its time. No count of days in the text.
4. **Privacy**
   - App lock: a PIN, with fingerprint or face if the phone has it.
   - Lock after: `Immediately · 1 minute · 5 minutes`.
   - Hide in recent apps: blanks the app switcher preview and blocks screenshots (always on
     while the app lock is on).
   - Hide widgets while locked: widgets say "Locked" and nothing else.
   - A short line saying what leaves the phone, in the words under Voice.
5. **Your data**: Export (plain JSON), Import (merges, never deletes), Backup to Google Drive
   (optional; your own Drive, encrypted with your passphrase).
6. **About**: version, What leaves this phone / privacy policy, source code, licences, Support
   us (Ko-fi), and The family (the other four apps, each with its mark and one line).

Rows look the same everywhere: title in `titleMedium`, one line of detail in `bodyMedium` muted,
a switch or the current value on the right, hairlines between groups, section names in
`titleSmall` ink (not letter-spaced capitals).

## Widgets and quick ways in

- Every app has at least one home-screen widget, drawn the same way: the theme's page colour at the
  opacity the widget transparency slider leaves, ink text, the accent for its one button, 24 dp corners (or the launcher's own radius on Android 12+),
  the app's name or the widget's subject in the first line, Inter only (widgets can't load EB
  Garamond), no icons standing in for words, tapping it opens the matching screen.
  - Stagira: a goal, your week, your ledger, a passage.
  - Lyceum: today's prompt; tap to write.
  - Telos: today's tasks; add a task.
  - Kairos: urge and panic, two buttons.
  - Galene: the colour that's playing, with play/pause.
- With the app lock on and "Hide widgets while locked" set, a widget shows "Locked" and the app's
  name only. Kairos's panic button is never hidden.
- Widget previews (`previewLayout`/`previewImage`) and descriptions say what the widget does in
  one plain line.

## Websites

The five sites share `docs/assets/site.css`, `site.js` and `_layouts/default.html`; change them in
all five. A home page is: the header on a slim bar of the cloth, an opening (a line naming the
app, in italic Garamond in the accent, the tagline as the heading, two or three sentences, one
button, one line of facts), the app's own screens in a phone framed in the cloth, then sections
with the heading on the left: How it works, a passage or line from the app (a full-width band on
the cloth, set in the middle), What it does, Privacy, Questions, The family, and the footer on the
cloth. No closing banner. Each site's colours come only from `cloth` and `foil` in `_config.yml`.

## Quotations

Stagira and Lyceum quote the Greek philosophers; any app may, under these rules.

- **Who:** Aristotle and Plato. Socrates wrote nothing: quote him only as he speaks in Plato's
  dialogues, and cite the dialogue ("Socrates, in Plato's *Apology* 38a"). Name another speaker
  the same way ("Clinias, in Plato's *Laws* 626e").
- **Which translations:** only public-domain English translations, checked against the Perseus
  Digital Library's TEI text (`PerseusDL/canonical-greekLit`, CC BY-SA 4.0):

  | Work | Translator (year) | Perseus file |
  |---|---|---|
  | Aristotle, *Nicomachean Ethics* | H. Rackham (1926) | `tlg0086.tlg010.perseus-eng2.xml` |
  | Aristotle, *Rhetoric* | J. H. Freese (1926) | `tlg0086.tlg038.perseus-eng2.xml` |
  | Plato, *Apology*, *Crito*, *Phaedo*, *Phaedrus* | H. N. Fowler (1914) | `tlg0059.tlg002` / `tlg003` / `tlg004` / `tlg012`, `perseus-eng2` |
  | Plato, *Theaetetus* | H. N. Fowler (1921) | `tlg0059.tlg006.perseus-eng2.xml` |
  | Plato, *Gorgias* | W. R. M. Lamb (1925) | `tlg0059.tlg023.perseus-eng2.xml` |
  | Plato, *Laws* | R. G. Bury (1926) | `tlg0059.tlg034.perseus-eng2.xml` |
  | Plato, *Republic*, Books I–V only | P. Shorey (1930) | `tlg0059.tlg030.perseus-eng2.xml` |

  Not yet: Rackham's *Politics* and Fyfe's *Poetics* (1932, public domain in the US from 2028),
  Tredennick's *Metaphysics* (1933, from 2029), Shorey's *Republic* VI–X (1935, from 2031).
- **The translator's words.** Every quotation is found in that text at the place it cites: work,
  book and chapter where there are any, and the Bekker page (Aristotle, e.g. 1106b) or Stephanus
  section (Plato, e.g. 38a), spoken by the speaker it names. No paraphrase; the only changes are
  the ones below.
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

## Quotations

Stagira and Lyceum quote the Greek philosophers; any app may, under these rules.

- **Who:** Aristotle and Plato. Socrates wrote nothing: quote him only as he speaks in Plato's
  dialogues, and cite the dialogue ("Socrates, in Plato's *Apology*").
- **Which translations:** only public-domain English translations, checked against the Perseus
  Digital Library's TEI text (`PerseusDL/canonical-greekLit`, CC BY-SA 4.0):

  | Work | Translator (year) | Perseus file |
  |---|---|---|
  | Aristotle, *Nicomachean Ethics* | H. Rackham (1926) | `tlg0086.tlg010.perseus-eng2.xml` |
  | Aristotle, *Rhetoric* | J. H. Freese (1926) | `tlg0086.tlg038.perseus-eng2.xml` |
  | Plato, *Apology*, *Phaedo*, *Phaedrus* | H. N. Fowler (1914) | `tlg0059.tlg002` / `tlg004` / `tlg012`, `perseus-eng2` |
  | Plato, *Republic*, Books I–V only | P. Shorey (1930) | `tlg0059.tlg030.perseus-eng2.xml` |

  Not yet: Rackham's *Politics* and Fyfe's *Poetics* (1932, public domain in the US from 2028),
  Tredennick's *Metaphysics* (1933, from 2029), Shorey's *Republic* VI–X (1935, from 2031).
- **Word for word.** Every quotation appears exactly in that text, with work, book and chapter
  where there are any, and the Bekker page (Aristotle, e.g. 1106b) or Stephanus page (Plato,
  e.g. 38a). An ellipsis marks a cut; nothing else changes. No paraphrase inside quotation marks.
- **Checked in CI.** Each app's `tools/verify_quotes.py` downloads the source text and fails the
  build on any quotation that doesn't match. A new work needs its source added there first.
- **Kairos:** no quotations in panic help; its built-in copy rules (CLAUDE.md) apply to any
  quotation it uses.

## Voice

- Plain, warm, second person, short sentences. No exclamation marks.
- No guilt, no pressure, no "you missed", no streak nagging.
- Privacy said simply and the same way everywhere: "No ads, no accounts. Everything stays on
  your phone." Optional backup is "your own Google Drive, encrypted with your passphrase".
- No medical, therapeutic or productivity-miracle claims.
