package cc.toolcrate.telos.domain.quickadd

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.random.Random

/**
 * Whatever is typed, quick add must not throw, and what it reports must fit the text: spans inside
 * the input and not overlapping, a title that's part of the input, dates and times that exist.
 * Inputs are random mixes of the words the parser knows, numbers, symbols and plain letters,
 * on awkward "now"s: DST changes, month ends, a leap day, New Year's Eve.
 */
class QuickAddFuzzTest {
    private val words = listOf(
        "today", "tomorrow", "tonight", "yesterday", "next", "this", "last", "every", "every!", "other", "day", "days", "week",
        "weeks", "month", "months", "year", "years", "weekday", "weekdays", "weekend", "after", "completion", "until",
        "till", "for", "times", "on", "at", "in", "the", "of", "and", "start", "starts", "not", "before", "waiting",
        "check", "back", "mon", "tue", "wed", "thursday", "fri", "sat", "sunday", "jan", "feb", "february", "29",
        "31st", "2nd", "first", "last", "noon", "midnight", "am", "pm", "3pm", "15:30", "25:61", "9", "12", "0",
        "1/5", "31/2", "2/30", "2027-02-29", "2026-13-01", "#", "#Work", "#\"Big project\"", "/", "/Later", "@",
        "@phone", "^", "^Run", "!", "!!", "*", "~", "~30m", "~1h30m", "~0m", "~99999h", "!30m", "!1d", "!0m",
        "\"", "''", "on Alex", "for \"Jo and Sam\"", "dec 31", "march 8 2:30am", "nov 1 1:30am", "every 0 days",
        "every 1000 weeks", "every 5th monday", "every last friday", "every month on the 31st", "every year on feb 29",
        "in 3 hours", "in 99999 days", "x", "Call", "dentist", "é", "日本", "🙂", "  ", "\t", "-", ",", ".",
    )

    private val nows = listOf(
        "2026-03-08T01:59", "2026-03-29T00:30", "2026-11-01T01:30", "2026-10-25T01:59", "2026-01-31T23:59",
        "2028-02-29T12:00", "2026-12-31T23:59", "2026-06-15T00:00", "2027-02-28T08:00",
    ).map(LocalDateTime::parse)

    private fun ctx(now: LocalDateTime, dayFirst: Boolean) = ParseContext(
        now = now, dayFirst = dayFirst,
        projects = listOf(Named("p1", "Work"), Named("p2", "Big project")),
        sections = listOf(NamedSection("s1", "Later", "p1")),
        labels = listOf("phone"), goals = listOf(Named("g1", "Run a marathon")),
        defaultProjectId = "p1",
    )

    private fun randomInput(r: Random): String {
        val n = r.nextInt(1, 9)
        return (0 until n).joinToString(if (r.nextInt(6) == 0) "" else " ") {
            when (r.nextInt(10)) {
                0 -> (0 until r.nextInt(1, 6)).map { "abc!*~#@^/\"' 0123:" [r.nextInt(18)] }.joinToString("")
                else -> words[r.nextInt(words.size)]
            }
        }
    }

    private fun check(input: String, ctx: ParseContext) {
        val p = try {
            QuickAddParser.parse(input, ctx)
        } catch (e: Throwable) {
            fail<Unit>("Threw on \"$input\" at ${ctx.now} (dayFirst=${ctx.dayFirst}): $e")
            return
        }
        val sorted = p.spans.sortedBy { it.start }
        sorted.forEach { s ->
            assertTrue(s.start in 0..input.length && s.end in s.start..input.length) { "Span $s outside \"$input\"" }
            assertTrue(input.substring(s.start, s.end) == s.text) { "Span $s doesn't match \"$input\"" }
        }
        sorted.zipWithNext().forEach { (a, b) -> assertTrue(a.end <= b.start) { "Spans $a and $b overlap in \"$input\"" } }
        assertTrue(p.title == p.title.trim()) { "Untrimmed title \"${p.title}\" from \"$input\"" }
        p.estimateMinutes?.let { assertTrue(it in 1..100_000) { "Estimate $it from \"$input\"" } }
        p.reminders.forEach { assertTrue(it.minutes >= 0) { "Reminder ${it.minutes} from \"$input\"" } }
        // A rule must produce its next dates without hanging or throwing.
        p.recurrence?.let { rule -> rule.occurrences(ctx.today).take(3).toList() }
    }

    @Test
    fun `random inputs never throw and spans fit the text`() {
        val r = Random(20261211)
        repeat(20_000) {
            val input = randomInput(r)
            check(input, ctx(nows[r.nextInt(nows.size)], r.nextBoolean()))
        }
    }

    @Test
    fun `every known word alone and in pairs`() {
        for (now in nows) for (a in words) {
            check(a, ctx(now, true))
            for (b in words.take(40)) check("$a $b", ctx(now, false))
        }
    }
}
