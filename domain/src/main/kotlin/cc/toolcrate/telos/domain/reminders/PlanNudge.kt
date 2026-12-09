package cc.toolcrate.telos.domain.reminders

import cc.toolcrate.telos.domain.time.WallTime
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The morning Plan note: once a day at a wall-clock time you choose, a quiet prompt to pick
 * today's Focus. Pure, so the timing is tested across DST changes, travel and missed mornings.
 *
 * - It follows the device's zone (floating, like due times): 08:00 stays 08:00 after a flight.
 * - In a spring-forward gap the time moves forward by the gap (WallTime's rule).
 * - At most once per local day. If the phone was off at that time, it still comes if it's no
 *   more than [LATE_WINDOW] late; after that the day is skipped rather than nagging at noon.
 * - It's not shown on a day whose Focus is already chosen.
 */
object PlanNudge {
    val LATE_WINDOW: Duration = Duration.ofHours(3)

    data class Decision(
        /** Show the note now. */
        val showNow: Boolean,
        /** When to check again: the next moment the note could be due. */
        val nextCheck: Instant,
    )

    /**
     * @param minuteOfDay the chosen time, 0..1439.
     * @param lastShown the local day the note was last shown, or null.
     * @param focusChosen whether today's Focus already has tasks.
     */
    fun decide(now: Instant, zone: ZoneId, minuteOfDay: Int, lastShown: LocalDate?, focusChosen: Boolean): Decision {
        val today = LocalDate.ofInstant(now, zone)
        val todayAt = WallTime.toInstant(today, minuteOfDay, zone)
        val tomorrowAt = WallTime.toInstant(today.plusDays(1), minuteOfDay, zone)
        val doneToday = lastShown != null && !lastShown.isBefore(today)
        return when {
            doneToday -> Decision(false, tomorrowAt)
            now.isBefore(todayAt) -> Decision(false, todayAt)
            Duration.between(todayAt, now) > LATE_WINDOW -> Decision(false, tomorrowAt)
            else -> Decision(!focusChosen, tomorrowAt)
        }
    }
}
