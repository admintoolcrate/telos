package cc.toolcrate.telos.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The family palette (docs/family-look.md, "Colour"): neutral greys, one accent, no red. */
class AccentTest {
    private fun isReddish(c: Color): Boolean = c.red > 0.5f && c.red > c.green * 1.4f && c.red > c.blue * 1.4f

    @Test fun monoAccentIsTheInk() {
        for (dark in listOf(false, true)) {
            val p = paper(dark, Accent.Mono)
            assertEquals(p.ink, p.accent)
            assertEquals(p.page, p.onAccent)
        }
    }

    @Test fun noRedAnywhere() {
        for (a in Accent.entries) for (dark in listOf(false, true)) {
            val p = paper(dark, a)
            listOf(p.page, p.card, p.raised, p.ink, p.muted, p.line, p.hairline, p.off, p.accent, p.accentSoft, p.onAccent)
                .forEach { assertTrue("$a ${if (dark) "night" else "day"}: $it", !isReddish(it)) }
        }
    }

    @Test fun storedNamesReadBack() {
        Accent.entries.forEach { assertEquals(it, Accent.of(it.name)) }
        assertEquals(Accent.Slate, Accent.of(null))
        assertEquals(Accent.Slate, Accent.of("Moss"))
    }
}
