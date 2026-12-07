package cc.toolcrate.telos.domain.quotes

/**
 * The few quotations Telos shows. Each is word for word from a public-domain translation, at the
 * passage cited; QuotesTest checks every one against the source text and fails the build if not.
 * Socrates wrote nothing: his words are credited to the author who reports them.
 */
data class Quote(
    val text: String,
    /** "Aristotle, Nicomachean Ethics I.1". */
    val work: String,
    /** Bekker page for Aristotle, Stephanus section for Plato: "1094a", "38a". */
    val ref: String,
    val translator: String,
    /** Which source file QuotesTest checks it against. */
    val source: String,
) {
    val citation: String get() = "$work, $ref · tr. $translator"
}

object Quotes {
    /** On the Goals page: the idea of an end that the app is named for. */
    val goals = Quote(
        text = "Every art and every investigation, and likewise every practical pursuit or undertaking, seems to aim at some good",
        work = "Aristotle, Nicomachean Ethics I.1",
        ref = "1094a",
        translator = "H. Rackham",
        source = "aristotle-nicomachean-ethics-rackham",
    )

    /** At the top of the quarterly review. */
    val review = Quote(
        text = "the unexamined life is not worth living",
        work = "Plato, Apology (Socrates speaking)",
        ref = "38a",
        translator = "H. N. Fowler",
        source = "plato-apology-fowler",
    )

    val all = listOf(goals, review)
}
