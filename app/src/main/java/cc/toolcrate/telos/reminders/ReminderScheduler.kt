package cc.toolcrate.telos.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import cc.toolcrate.telos.data.Prefs
import cc.toolcrate.telos.data.ScheduledAlarm
import cc.toolcrate.telos.data.TelosDatabase
import cc.toolcrate.telos.data.TimeSource
import cc.toolcrate.telos.domain.reminders.PlanNudge
import cc.toolcrate.telos.domain.reminders.PlannedAlarm
import cc.toolcrate.telos.domain.reminders.ReminderPlanner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps AlarmManager in step with the database. [reconcile] is safe to call any time: after
 * writes, at boot, on time or zone changes, and from a periodic worker as a safety net.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: TelosDatabase,
    private val time: TimeSource,
    private val notifier: Notifier,
    private val prefs: Prefs,
    private val device: cc.toolcrate.telos.data.DeviceIdentity,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val lock = Mutex()
    private val planLock = Mutex()

    /**
     * Whether this process has registered every wanted alarm with the system yet. The alarms
     * table outlives the system's own alarms, which a reboot or a force stop clears; both start a
     * new process, so the first reconcile in each process registers everything again.
     */
    @Volatile private var registered = false

    /** Whether exact alarms are allowed; without them reminders may arrive a few minutes late. */
    fun exactAllowed(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    /**
     * [reRegister]: register every wanted alarm again, even ones the table says are set (exact
     * alarms were just allowed, so inexact ones should become exact; or they may have been lost).
     */
    suspend fun reconcile(reRegister: Boolean = false) = lock.withLock {
        val now = Instant.ofEpochMilli(time.now())
        val tasks = db.tasks().withReminders()
        val plan = ReminderPlanner.plan(tasks, db.reminders().all(), now, time.zone())
        val today = LocalDate.ofInstant(now, time.zone()).toEpochDay()
        notifier.dismissStale(tasks, focusChosen = db.tasks().focusChosen(today))
        val (dueNow, later) = plan.partition { !it.fireAt.isAfter(now) }

        val previous = db.alarms().all().associateBy { it.reminderId }
        val wanted = later.associateBy { it.reminderId }
        // Cancel alarms no longer wanted or at a different time.
        val stale = previous.values.filter { old -> wanted[old.reminderId]?.fireAt?.toEpochMilli() != old.triggerAt }
        stale.forEach { alarms.cancel(pending(it.reminderId, it.requestCode, 0)) }
        db.alarms().delete(stale.map { it.reminderId })

        val all = reRegister || !registered
        val added = if (all) later else later.filter { p -> previous[p.reminderId]?.triggerAt != p.fireAt.toEpochMilli() }
        added.forEach { p -> set(p) }
        db.alarms().upsertAll(added.map { ScheduledAlarm(it.reminderId, requestCode(it.reminderId), it.fireAt.toEpochMilli()) })
        registered = true

        dueNow.forEach { deliver(it) }
    }.also { reconcilePlan() }

    /**
     * The morning Plan note: shows it if it's due (PlanNudge decides), and sets one alarm for the
     * next check. [settingsChanged]: called because the note was switched on or its time moved;
     * then a time already past today doesn't ring at once, it starts tomorrow.
     */
    suspend fun reconcilePlan(settingsChanged: Boolean = false) = planLock.withLock {
        val s = prefs.current()
        val pi = planPending()
        if (!s.morningPlan) {
            alarms.cancel(pi)
            return@withLock
        }
        val now = Instant.ofEpochMilli(time.now())
        val zone = time.zone()
        val today = LocalDate.ofInstant(now, zone).toEpochDay()
        val focusChosen = db.tasks().focusChosen(today)
        val d = PlanNudge.decide(now, zone, s.morningPlanMinute, s.lastPlanNudge?.let(LocalDate::ofEpochDay), focusChosen)
        if (d.showNow && !settingsChanged) notifier.showPlan()
        // Shown, or switched on after today's time: today counts as done either way.
        if (d.showNow || settingsChanged && LocalDate.ofInstant(d.nextCheck, zone).toEpochDay() > today) {
            prefs.update { copy(lastPlanNudge = today) }
        }
        set(d.nextCheck.toEpochMilli(), pi)
    }

    /** Called when an alarm rings. Re-checks the plan, so a moved or completed task never rings stale. */
    suspend fun fire(reminderId: String) {
        val now = Instant.ofEpochMilli(time.now())
        val plan = ReminderPlanner.plan(db.tasks().withReminders(), db.reminders().all(), now.plusSeconds(60), time.zone())
        plan.firstOrNull { it.reminderId == reminderId && !it.fireAt.isAfter(now.plusSeconds(60)) }?.let { deliver(it) }
        db.alarms().delete(listOf(reminderId))
        reconcile()
    }

    private suspend fun deliver(p: PlannedAlarm) {
        val task = db.tasks().get(p.taskId) ?: return
        // Notifications off or not yet allowed: leave it undelivered, so it still arrives (quietly,
        // within a day) once they're allowed, instead of being marked as rung and lost.
        if (!notifier.show(task, p.reminderId, quiet = p.missed)) return
        val r = db.reminders().get(p.reminderId) ?: return
        // A write like any other: stamped, so a backup merge carries it (and the other phone
        // doesn't ring again for the same moment).
        db.reminders().upsert(r.copy(lastFiredFor = p.nominal.toEpochMilli(), snoozedUntil = null, updatedAt = time.now(), deviceId = device.deviceId))
    }

    private fun set(p: PlannedAlarm) =
        set(p.fireAt.toEpochMilli(), pending(p.reminderId, requestCode(p.reminderId), PendingIntent.FLAG_UPDATE_CURRENT))

    private fun set(at: Long, pi: PendingIntent) {
        if (exactAllowed()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun pending(reminderId: String, code: Int, flags: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code,
            // The data makes each reminder's intent distinct, even if two ids share a hash code.
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE)
                .setData(android.net.Uri.fromParts("telos", "reminder/$reminderId", null))
                .putExtra(ReminderReceiver.EXTRA_REMINDER, reminderId),
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun planPending(): PendingIntent = PendingIntent.getBroadcast(
        context, PLAN_REQUEST,
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_PLAN),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        /** Fixed: there is only ever one morning note alarm. */
        const val PLAN_REQUEST = 0x504C414E
        fun requestCode(reminderId: String): Int = reminderId.hashCode()
    }
}
