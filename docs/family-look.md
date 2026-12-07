# The ToolCrate family look

Stagira, Lyceum, Telos and Kairos are one family: quiet, private, bookish tools. This page is
the same in all four repositories; change it in all four together. Stagira is the reference
implementation (`ui/Theme.kt`, `ui/ToneTokens.kt`).

## Colour: Mono

Black on white, white on black. No cream, no sepia, no tinted pages.

| Token | Light | Dark | Use |
|---|---|---|---|
| page | `#FFFFFF` | `#000000` | background, surface |
| card | `#F7F7F6` | `#0E0E0E` | cards, sheets |
| raised | `#F0F0EE` | `#171717` | pressed, selected containers |
| high | `#F3F3F2` | `#121212` | surfaceContainerHigh |
| tint | `#ECECEA` | `#262626` | soft fill for chosen or kept things |
| ink | `#111111` | `#FFFFFF` | text, primary buttons, marks |
| muted | `#6E6E6E` | `#9A9A9A` | secondary text |
| line | `#CFCFCC` | `#3A3A3A` | outlines |
| hairline | `#EAEAE8` | `#1C1C1C` | dividers |
| gold | `#A8834E` | `#D6B47A` | the one accent, used sparingly: a milestone, a highlight |

- Material roles: primary = ink, secondary = ink, secondaryContainer = tint, tertiary = gold,
  outline = line, outlineVariant = hairline, surfaceContainerLow = card.
- **No alarm red.** Errors and warnings are said in words, in ink. (Telos's priority colours are
  the one exception, and always come with a text or shape cue.)
- Dark mode is true black.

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
  Kairos: wave in a circle). No accent colour in the mark. Monochrome themed icon provided.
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

## Voice

- Plain, warm, second person, short sentences. No exclamation marks.
- No guilt, no pressure, no "you missed", no streak nagging.
- Privacy said simply and the same way everywhere: "No ads, no accounts. Everything stays on
  your phone." Optional backup is "your own Google Drive, encrypted with your passphrase".
- No medical, therapeutic or productivity-miracle claims.
