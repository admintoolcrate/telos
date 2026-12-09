package cc.toolcrate.telos.domain.quotes

/**
 * The few quotations Telos shows, under the family rules (docs/family-look.md → Quotations).
 * Each is the translator's words at the passage cited, and reads as a whole sentence: a capital
 * at the start, a full stop at the end. The only edits allowed are the family's: a leading
 * connective left off ("Moreover", "For", …) with the next word capitalised, a sentence ended
 * early on a full stop, and "…" for words left out in the middle. QuotesTest and
 * tools/verify_quotes.py check every one against the source text.
 * Socrates wrote nothing: his words are credited to the author who reports them.
 */
data class Quote(
    /** As shown, without the inverted commas the screen adds. */
    val text: String,
    /** "Aristotle, Nicomachean Ethics I.1". */
    val work: String,
    /** Bekker page for Aristotle, Stephanus section for Plato: "1094a", "38a". */
    val ref: String,
    val translator: String,
    /** Which source file QuotesTest checks it against. */
    val source: String,
) {
    /** "Aristotle, Nicomachean Ethics I.1, 1094a, tr. H. Rackham". */
    val citation: String get() = "$work, $ref, tr. $translator"
}

object Quotes {
    /** On the Goals page: the idea of an end that the app is named for. */
    val goals = Quote(
        text = "Every art and every investigation, and likewise every practical pursuit or undertaking, seems to aim at some good.",
        work = "Aristotle, Nicomachean Ethics I.1",
        ref = "1094a",
        translator = "H. Rackham",
        source = "aristotle-nicomachean-ethics-rackham",
    )

    /** At the top of the quarterly review: a season is judged over its length, not by one day. */
    val review = Quote(
        text = "To be happy takes a complete lifetime; for one swallow does not make spring, nor does one fine day.",
        work = "Aristotle, Nicomachean Ethics I.7",
        ref = "1098a",
        translator = "H. Rackham",
        source = "aristotle-nicomachean-ethics-rackham",
    )

    val all = listOf(goals, review)
}
