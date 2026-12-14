package cc.toolcrate.telos.domain.recurrence

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.random.Random

/**
 * Random rules, checked against what any rule must do: occurrences only move forward, each one
 * matches the rule, none falls before the anchor or after "until", the text codec round-trips,
 * and completing a task on time lands on the very next occurrence, never skipping one.
 */
class RecurrencePropertyTest {
    private fun randomRule(r: Random): Recurrence {
        val freq = Freq.entries[r.nextInt(4)]
        val anchor = LocalDate.of(2024, 1, 1).plusDays(r.nextLong(0, 1500))
        val ordinal = if (freq == Freq.MONTHLY || freq == Freq.YEARLY) {
            if (r.nextInt(3) == 0) WeekdayOrdinal(listOf(1, 2, 3, 4, 5, -1, -2)[r.nextInt(7)], DayOfWeek.of(r.nextInt(1, 8))) else null
        } else null
        return Recurrence(
            freq = freq,
            interval = listOf(1, 1, 1, 2, 3, 6, 13)[r.nextInt(7)],
            mode = if (r.nextInt(4) == 0) RepeatMode.AFTER_COMPLETION else RepeatMode.SCHEDULE,
            byWeekdays = if (freq == Freq.WEEKLY && r.nextBoolean()) DayOfWeek.entries.filter { r.nextBoolean() }.toSet() else emptySet(),
            byMonthDays = if (ordinal == null && freq != Freq.DAILY && freq != Freq.WEEKLY && r.nextBoolean())
                List(r.nextInt(1, 3)) { listOf(1, 15, 28, 29, 30, 31, -1, -2)[r.nextInt(8)] } else emptyList(),
            ordinal = ordinal,
            byMonth = if (freq == Freq.YEARLY && r.nextBoolean()) r.nextInt(1, 13) else null,
            anchor = anchor,
            until = if (r.nextInt(4) == 0) anchor.plusDays(r.nextLong(0, 800)) else null,
            remaining = if (r.nextInt(5) == 0) r.nextInt(1, 6) else null,
        )
    }

    @Test
    fun `random rules behave`() {
        val r = Random(42)
        repeat(3_000) {
            val rule = randomRule(r)
            val dates = rule.occurrences().take(30).toList()
            dates.zipWithNext().forEach { (a, b) -> assertTrue(a < b) { "Not increasing: $a, $b for $rule" } }
            dates.forEach { d ->
                assertTrue(d >= rule.anchor) { "$d before the anchor of $rule" }
                rule.until?.let { u -> assertTrue(d <= u) { "$d after until in $rule" } }
                assertTrue(rule.matches(d)) { "$d doesn't match $rule" }
            }
            assertEquals(rule, RecurrenceCodec.decode(RecurrenceCodec.encode(rule))) { "Codec round trip for $rule" }

            // Completing on the due day moves to the next occurrence, exactly.
            if (rule.mode == RepeatMode.SCHEDULE && rule.remaining == null && dates.size >= 2) {
                val next = rule.advance(dates[0], dates[0])
                assertEquals(dates[1], next?.due) { "Completing ${dates[0]} on time skipped to ${next?.due} for $rule" }
            }
            // After completion: always strictly later than the completion.
            if (rule.mode == RepeatMode.AFTER_COMPLETION && dates.isNotEmpty()) {
                rule.advance(dates[0], dates[0])?.let { assertTrue(it.due > dates[0]) { "Not later: $it for $rule" } }
            }
            rule.describe()
        }
    }
}
