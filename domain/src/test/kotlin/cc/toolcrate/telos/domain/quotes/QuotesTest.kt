package cc.toolcrate.telos.domain.quotes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Every quotation must appear word for word in its translation, and the nearest passage marker
 * before it (Bekker page, or Stephanus section) must be the one cited.
 */
class QuotesTest {
    private val markerUnit = mapOf(
        "aristotle-nicomachean-ethics-rackham" to "page",
        "plato-apology-fowler" to "section",
    )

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
        return s.replace(Regex("\\s+"), " ")
    }

    private fun normal(s: String) = s.replace('’', '\'').replace('‘', '\'').replace('“', '"').replace('”', '"')

    @Test
    fun `every quotation is word for word at the passage it cites`() {
        for (q in Quotes.all) {
            val xml = javaClass.getResource("/sources/${q.source}.xml")!!.readText()
            val text = normal(flatten(xml, markerUnit.getValue(q.source)))
            val at = text.indexOf(normal(q.text))
            assertTrue(at >= 0, "Not found word for word: “${q.text}” in ${q.source}")
            val marker = Regex("⟦([^⟧]+)⟧").findAll(text.substring(0, at)).lastOrNull()?.groupValues?.get(1)
            assertEquals(q.ref, marker, "“${q.text}” is cited at ${q.ref} but sits at $marker")
        }
    }

    @Test
    fun `a misquotation or a wrong reference fails`() {
        val xml = javaClass.getResource("/sources/plato-apology-fowler.xml")!!.readText()
        val text = normal(flatten(xml, "section"))
        assertTrue(text.indexOf("an unexamined life is not worth living") < 0)
        val at = text.indexOf(Quotes.review.text)
        val marker = Regex("⟦([^⟧]+)⟧").findAll(text.substring(0, at)).last().groupValues[1]
        assertTrue(marker != "38b")
    }

    @Test
    fun citations() {
        assertEquals("Aristotle, Nicomachean Ethics I.1, 1094a · tr. H. Rackham", Quotes.goals.citation)
        assertEquals("Socrates, in Plato's Apology, 38a · tr. H. N. Fowler", Quotes.review.citation)
        assertEquals("…the unexamined life is not worth living…", Quotes.review.display)
        assertTrue(Quotes.goals.display.endsWith("aim at some good…"))
    }
}
