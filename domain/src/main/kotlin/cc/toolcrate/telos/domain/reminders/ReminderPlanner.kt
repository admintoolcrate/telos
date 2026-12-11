package cc.toolcrate.telos.domain.reminders

import cc.toolcrate.telos.domain.model.Reminder
import cc.toolcrate.telos.domain.model.ReminderKind
import cc.toolcrate.telos.domain.model.Task
import cc.toolcrate.telos.domain.time.WallTime
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * One alarm to register. [nominal] is the moment the reminder is *for* (stored as
 * `lastFiredFor` once delivered, so it never fires twice); [fireAt] is when to ring, which
 * differs when snoozed or when catching up on a missed one.
 */
data class PlannedAlarm(
    val reminderId: String,
    val taskId: String,
    val nominal: Instant,
    val fireAt: Instant,
    /** Missed while the phone was off or the app was stopped; deliver quietly, now. */
    val missed: Boolean = false,
)

/**
 * Works out which reminders should ring and when, from the records alone. Pure, so the
 * hard cases (DST, time-zone changes, reboots, snoozes) are unit-tested.
 */
object ReminderPlanner {
    /** All-day tasks have no time; "30 minutes before" counts back from this. */
    const val ALL_DAY_MINUTE = 9 * 60

    /** Missed reminders older than this are dropped instead of delivered late. */
    val MISSED_WINDOW: Duration = Duration.ofHours(24)

    /**
     * Up to this late still counts as on time, and rings out loud: an alarm is planned a minute
     * ahead when it rings, and inexact alarms (no exact-alarm permission) can be minutes late.
     * Later than this, it was missed (the phone was off) and is delivered quietly.
     */
    val ON_TIME_GRACE: Duration = Duration.ofMinutes(15)

    /** AlarmManager allows ~500 per app; keep well under, and reconcile often. */
    const val LIMIT = 64

    /** The moment [r] is for, in [zone] (the device's) unless the task is pinned to another zone. */
    fun nominal(r: Reminder, task: Task, zone: ZoneId): Instant? = when (r.kind) {
        ReminderKind.AT -> {
            val day = r.atDate ?: return null
            val minute = r.atMinute ?: return null
            WallTime.toInstant(day, minute, task.dueZone, zone)
        }
        ReminderKind.BEFORE -> {
            val day = task.dueDate ?: return null
            val before = r.minutesBefore ?: return null
            WallTime.toInstant(day, task.dueMinute ?: ALL_DAY_MINUTE, task.dueZone, zone).minus(Duration.ofMinutes(before.toLong()))
        }
    }

    fun plan(tasks: Collection<Task>, reminders: Collection<Reminder>, now: Instant, zone: ZoneId, limit: Int = LIMIT): List<PlannedAlarm> {
        val byId = tasks.associateBy { it.id }
        return reminders.asSequence()
            .filter { it.deletedAt == null }
            .mapNotNull { r ->
                val task = byId[r.taskId] ?: return@mapNotNull null
                if (task.deletedAt != null || task.trashedAt != null || task.completedAt != null) return@mapNotNull null
                // One damaged record (a minute out of range, from an import) mustn't stop the rest.
                val nominal = runCatching { nominal(r, task, zone) }.getOrNull() ?: return@mapNotNull null
                val snooze = r.snoozedUntil?.let(Instant::ofEpochMilli)
                fun late(at: Instant) = Duration.between(at, now) > ON_TIME_GRACE
                when {
                    // Snoozed: rings at the snooze time, even if that's slightly past.
                    snooze != null -> PlannedAlarm(r.id, task.id, nominal, if (snooze.isBefore(now)) now else snooze, missed = late(snooze))
                    r.lastFiredFor == nominal.toEpochMilli() -> null
                    // A moment from before the reminder was set (a reminder added to a task due
                    // earlier today): nothing was missed.
                    nominal.toEpochMilli() < r.createdAt -> null
                    !nominal.isAfter(now) && Duration.between(nominal, now) > MISSED_WINDOW -> null
                    !nominal.isAfter(now) -> PlannedAlarm(r.id, task.id, nominal, now, missed = late(nominal))
                    else -> PlannedAlarm(r.id, task.id, nominal, nominal)
                }
            }
            .sortedBy { it.fireAt }
            .take(limit)
            .toList()
    }
}
