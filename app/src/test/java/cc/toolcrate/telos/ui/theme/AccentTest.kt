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
            listOf(p.page, p.card, p.raised, p.ink, p.muted, p.line, p.outline, p.hairline, p.off, p.accent, p.accentSoft, p.onAccent)
                .forEach { assertTrue("$a ${if (dark) "night" else "day"}: $it", !isReddish(it)) }
        }
    }

    private fun luminance(c: Color): Double {
        fun ch(v: Float): Double = if (v <= 0.03928f) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    /** Text reads at 4.5:1; the edge of a field, chip or choice shows at 3:1 (WCAG 1.4.3, 1.4.11). */
    @Test fun textAndOutlinesHaveEnoughContrast() {
        for (dark in listOf(false, true)) {
            val p = paper(dark)
            for (bg in listOf(p.page, p.card)) {
                assertTrue("ink ${if (dark) "night" else "day"}", contrast(p.ink, bg) >= 4.5)
                assertTrue("muted ${if (dark) "night" else "day"}", contrast(p.muted, bg) >= 4.5)
                assertTrue("outline ${if (dark) "night" else "day"}", contrast(p.outline, bg) >= 3.0)
            }
        }
    }

    @Test fun storedNamesReadBack() {
        Accent.entries.forEach { assertEquals(it, Accent.of(it.name)) }
        assertEquals(Accent.Mono, Accent.of(null))
        assertEquals(Accent.Mono, Accent.of("Moss"))
    }
}
