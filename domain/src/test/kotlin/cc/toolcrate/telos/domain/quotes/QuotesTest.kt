package cc.toolcrate.telos.domain.quotes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Every quotation is the translator's words at the passage it cites, and reads as a whole
 * sentence (docs/family-look.md → Quotations). The only edits allowed: a leading connective left
 * off with the next word capitalised, a sentence ended early on a full stop, and " … " for words
 * left out in the middle of one sentence. tools/verify_quotes.py applies the same rules to the
 * live Perseus text.
 */
class QuotesTest {
    private val markerUnit = mapOf(
        "aristotle-nicomachean-ethics-rackham" to "page",
    )

    /** Words that point back to text the reader can't see; the family rule lets us leave them off. */
    private val connective = Regex(
        "(?:^|[.?!⟧]) *(?:Moreover|For|And|But|Hence|Thus|Therefore|Similarly|So|Again|Now|Accordingly|Indeed|Then|Also),? *$",
    )
    private val boundary = Regex("(?:^|[.?!⟧]) *$")

    /** The text with notes removed, markers kept as ⟦n⟧, tags dropped and spacing normalised. */
    private fun flatten(xml: String, unit: String): String {
        var s = xml.replace(Regex("<note\\b.*?</note>", RegexOption.DOT_MATCHES_ALL), " ")
        s = s.replace(Regex("<milestone\\b[^>]*>")) { m ->
            val tag = m.value
            val u = Regex("unit=\"([^\"]+)\"").find(tag)?.groupValues?.get(1)
            val n = Regex("\\bn=\"([^\"]+)\"").find(tag)?.groupValues?.get(1)
            if (u == unit && n != null) " ⟦$n⟧ " else " "
        }
        s = s.replace(Regex("<[^>]+>"), " ")
        return normal(s.replace(Regex("\\s+"), " "))
    }

    private fun normal(s: String) = s.replace('’', '\'').replace('‘', '\'').replace('“', '"').replace('”', '"')

    private fun source(name: String) =
        flatten(javaClass.getResource("/sources/$name.xml")!!.readText(), markerUnit.getValue(name))

    /** Where [quote] starts in [body] under the whole-sentence rules, or null if it isn't there. */
    private fun locate(body: String, quote: String): Int? {
        val q = normal(quote)
        val end = q.last()
        if (end != '.' && end != '?') return null
        val parts = q.dropLast(1).split(" … ")
        val first = parts.first()
        for (form in listOf(first, first.replaceFirstChar { it.lowercase() }).distinct()) {
            var from = 0
            while (true) {
                val at = body.indexOf(form, from).takeIf { it >= 0 } ?: break
                from = at + 1
                val before = body.substring(maxOf(0, at - 40), at)
                val startOk = if (form[0].isUpperCase()) boundary.containsMatchIn(before) else connective.containsMatchIn(before)
                if (!startOk) continue
                var pos = at + form.length
                var ok = true
                for (part in parts.drop(1)) {
                    val next = body.indexOf(part, pos)
                    if (next < 0 || body.substring(pos, next).any { it in ".?!" }) { ok = false; break }
                    pos = next + part.length
                }
                if (!ok || pos >= body.length) continue
                val stop = body[pos]
                if (if (end == '?') stop == '?' else stop in ".;:,—") return at
            }
        }
        return null
    }

    @Test
    fun `every quotation is a whole sentence`() {
        for (q in Quotes.all) {
            assertTrue(q.text.first().isUpperCase(), "Must start with a capital: “${q.text}”")
            assertTrue(q.text.last() == '.' || q.text.last() == '?', "Must end with a full stop: “${q.text}”")
            assertTrue(!q.text.startsWith("…") && !q.text.trimEnd('.', '?').endsWith("…"), "No leading or trailing ellipsis: “${q.text}”")
            assertTrue('"' !in q.text && '“' !in q.text && '”' !in q.text, "The screen adds the inverted commas: “${q.text}”")
        }
    }

    @Test
    fun `every quotation is the translator's words at the passage it cites`() {
        for (q in Quotes.all) {
            val text = source(q.source)
            val at = locate(text, q.text)
            assertNotNull(at, "Not found under the whole-sentence rules: “${q.text}” in ${q.source}")
            val marker = Regex("⟦([^⟧]+)⟧").findAll(text.substring(0, at!!)).lastOrNull()?.groupValues?.get(1)
            assertEquals(q.ref, marker, "“${q.text}” is cited at ${q.ref} but sits at $marker")
        }
    }

    @Test
    fun `only the family's edits are allowed`() {
        val ethics = source("aristotle-nicomachean-ethics-rackham")
        // As printed, and with the leading "Moreover," left off.
        assertNotNull(locate(ethics, "Moreover, to be happy takes a complete lifetime; for one swallow does not make spring, nor does one fine day."))
        assertNotNull(locate(ethics, "To be happy takes a complete lifetime."))
        // Starting mid-clause, after a semicolon, is not a whole sentence.
        assertNull(locate(ethics, "One swallow does not make spring, nor does one fine day."))
        // A changed word fails.
        assertNull(locate(ethics, "To be happy takes a whole lifetime."))
        // A cut in the middle, within one sentence.
        assertNotNull(locate(ethics, "To be happy takes a complete lifetime; … nor does one fine day."))
        // A trailing ellipsis is not a sentence end.
        assertNull(locate(ethics, "To be happy takes a complete lifetime…"))
        // Ending early where the source runs on without a pause.
        assertNull(locate(ethics, "To be happy takes a complete."))
    }

    @Test
    fun citations() {
        assertEquals("Aristotle, Nicomachean Ethics I.1, 1094a, tr. H. Rackham", Quotes.goals.citation)
        assertEquals("Aristotle, Nicomachean Ethics I.7, 1098a, tr. H. Rackham", Quotes.review.citation)
    }
}
