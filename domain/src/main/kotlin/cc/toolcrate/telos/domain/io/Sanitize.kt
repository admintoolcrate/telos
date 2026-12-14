package cc.toolcrate.telos.domain.io

import cc.toolcrate.telos.domain.model.OrderKeys
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.recurrence.RecurrenceCodec
import cc.toolcrate.telos.domain.time.WallTime
import java.time.LocalDate

/**
 * Makes a decoded export or backup safe to store. A hand-edited or damaged file can hold values
 * the app can't show (a minute past midnight, a date in the year 50,000, an order key with
 * spaces); left in, they would crash the screens that draw them, or stop new tasks being added
 * to a project. Each such value becomes "not set", or a usable key; everything else, timestamps
 * and devices included, is left alone, so merging works as before.
 */
object Sanitize {
    /** Year 1900 to 2999: wide enough for any real task, narrow enough to format. */
    private val MIN_DAY = LocalDate.of(1900, 1, 1).toEpochDay()
    private val MAX_DAY = LocalDate.of(2999, 12, 31).toEpochDay()
    private const val MAX_ESTIMATE = 100_000
    private const val MAX_BEFORE = 366 * 24 * 60

    private fun day(d: Long?) = d?.takeIf { it in MIN_DAY..MAX_DAY }
    private fun minute(m: Int?) = m?.takeIf { it in 0 until WallTime.MINUTES_PER_DAY }
    private fun key(k: String) = k.takeIf { OrderKeys.isValid(it) } ?: OrderKeys.FIRST

    fun snapshot(s: Snapshot): Snapshot = s.copy(
        projects = s.projects.map { it.copy(orderKey = key(it.orderKey)) },
        sections = s.sections.map { it.copy(orderKey = key(it.orderKey)) },
        labels = s.labels.map { it.copy(orderKey = key(it.orderKey)) },
        filters = s.filters.map { it.copy(orderKey = key(it.orderKey)) },
        goals = s.goals.map { it.copy(orderKey = key(it.orderKey), targetDate = day(it.targetDate)) },
        tasks = s.tasks.map { t ->
            val due = day(t.dueDate)
            t.copy(
                dueDate = due,
                dueMinute = if (due == null) null else minute(t.dueMinute),
                dueZone = t.dueZone?.takeIf { WallTime.zoneOrNull(it) != null },
                recurrence = t.recurrence?.takeIf { RecurrenceCodec.decode(it) != null },
                orderKey = key(t.orderKey),
                focusOn = day(t.focusOn),
                startDate = day(t.startDate),
                waitingUntil = day(t.waitingUntil),
                estimateMinutes = t.estimateMinutes?.takeIf { it in 1..MAX_ESTIMATE },
            )
        },
        reminders = s.reminders.map { r ->
            r.copy(
                atDate = day(r.atDate),
                atMinute = minute(r.atMinute),
                minutesBefore = r.minutesBefore?.takeIf { it in 0..MAX_BEFORE },
            )
        },
        completions = s.completions.map { it.copy(occurrenceDate = day(it.occurrenceDate)) },
    )
}
