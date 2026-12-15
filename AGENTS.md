# Telos specialist

Start with `CLAUDE.md`, `STATUS.md` and `DEVELOPING.md`. Read the
[family working conventions](https://github.com/admintoolcrate/toolcrate-family/blob/main/CLAUDE.md)
and the lead instructions and approved identity and copy in `toolcrate-family`. Use `docs/family-look.md` for the
shared rules in this checkout. Treat the Android app and its website in `docs/` as one product.

Preserve the thread from why to now. Android sources live under `app/src/main/java/cc/toolcrate/telos/`. Keep parsing and scheduling rules in `domain/` and the Compose surface in `app/`. Reuse the parser for live chips, retain editable input, and preserve offline capture, injected time and syncable-row tombstones.

Run `./gradlew assembleDebug lintDebug test` and follow the test and screenshot instructions in `CLAUDE.md`.
For visible changes, verify accessibility and responsive behavior where applicable. Use an
independent branch and open a PR against the current published branch. Leave shared files and
family Todoist coordination with the lead.

## First assignment

Build the approved goal thread in `ui/goals/GoalScreens.kt`, using the existing goal summary and task links. Check goals with no next step, large text and TalkBack reading order. Preserve the live quick-add chips already in `QuickAddPanel.kt`.
