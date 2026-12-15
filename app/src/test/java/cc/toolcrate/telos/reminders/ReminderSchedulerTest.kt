package cc.toolcrate.telos.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cc.toolcrate.telos.data.FakeTime
import cc.toolcrate.telos.data.Prefs
import cc.toolcrate.telos.data.Repository
import cc.toolcrate.telos.data.TelosDatabase
import cc.toolcrate.telos.data.inMemoryDb
import cc.toolcrate.telos.data.testRepository
import cc.toolcrate.telos.domain.model.ReminderSpec
import cc.toolcrate.telos.domain.model.TaskDraft
import cc.toolcrate.telos.domain.recurrence.Freq
import cc.toolcrate.telos.domain.recurrence.Recurrence
import cc.toolcrate.telos.domain.recurrence.RecurrenceCodec
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class ReminderSchedulerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val time = FakeTime(Instant.parse("2026-11-19T10:00:00Z"), ZoneId.of("America/New_York"))
    private lateinit var db: TelosDatabase
    private lateinit var repo: Repository
    private lateinit var scheduler: ReminderScheduler
    private val alarms get() = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val notifications get() = shadowOf(app.getSystemService(NotificationManager::class.java))

    @Before
    fun setUp() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        db = inMemoryDb()
        repo = testRepository(db, time)
        repo.ensureInbox()
        scheduler = ReminderScheduler(app, db, time, Notifier(app, Prefs(app), time), Prefs(app), cc.toolcrate.telos.data.DeviceIdentity(app, time))
        // Only this test's alarms.
        alarms.scheduledAlarms.toList().forEach { alarms.scheduledAlarms.remove(it) }
    }

    private fun day(s: String) = LocalDate.parse(s).toEpochDay()

    @Test
    fun `reconcile registers an exact alarm at the planned instant`() = runTest {
        repo.addTask(TaskDraft("Dentist", dueDate = day("2026-11-20"), dueMinute = 15 * 60, reminders = listOf(ReminderSpec.Before(30))))
        scheduler.reconcile()
        val next = alarms.nextScheduledAlarm
        assertNotNull(next)
        assertEquals(Instant.parse("2026-11-20T19:30:00Z").toEpochMilli(), next!!.triggerAtTime)
        assertEquals(1, db.alarms().all().size)
    }

    private fun newProcess() =
        ReminderScheduler(app, db, time, Notifier(app, Prefs(app), time), Prefs(app), cc.toolcrate.telos.data.DeviceIdentity(app, time))

    private fun clearSystemAlarms() = alarms.scheduledAlarms.toList().forEach { alarms.scheduledAlarms.remove(it) }

    private fun reminderAlarms() = alarms.scheduledAlarms.filter {
        shadowOf(it.operation).savedIntent.action == ReminderReceiver.ACTION_FIRE
    }

    @Test
    fun `a reboot clears the system's alarms, and the next process sets them again`() = runTest {
        repo.addTask(TaskDraft("Dentist", dueDate = day("2026-11-20"), dueMinute = 15 * 60, reminders = listOf(ReminderSpec.Before(30))))
        scheduler.reconcile()
        assertEquals(1, reminderAlarms().size)
        // The phone restarts: the system forgets every alarm, but the alarms table remembers them.
        clearSystemAlarms()
        assertEquals(1, db.alarms().all().size)
        val afterBoot = newProcess()
        afterBoot.reconcile()
        assertEquals(Instant.parse("2026-11-20T19:30:00Z").toEpochMilli(), reminderAlarms().single().triggerAtTime)
        // Later reconciles in the same process leave a set alarm alone.
        afterBoot.reconcile()
        assertEquals(1, reminderAlarms().size)
    }

    @Test
    fun `the boot receiver path registers every alarm again`() = runTest {
        repo.addTask(TaskDraft("Dentist", dueDate = day("2026-11-20"), dueMinute = 15 * 60, reminders = listOf(ReminderSpec.Before(30))))
        repo.addTask(TaskDraft("Pills", dueDate = day("2026-11-21"), dueMinute = 8 * 60, reminders = listOf(ReminderSpec.Before(0))))
        scheduler.reconcile()
        clearSystemAlarms()
        // Same process (exact alarms were just allowed, or the system dropped them): reRegister.
        scheduler.reconcile(reRegister = true)
        assertEquals(2, reminderAlarms().size)
        assertEquals(2, db.alarms().all().size)
    }

    @Test
    fun `moving the task moves the alarm, completing it cancels`() = runTest {
        val t = repo.addTask(TaskDraft("Call", dueDate = day("2026-11-20"), dueMinute = 9 * 60, reminders = listOf(ReminderSpec.Before(0))))
        scheduler.reconcile()
        repo.updateTask(repo.task(t.id)!!.copy(dueMinute = 11 * 60))
        scheduler.reconcile()
        assertEquals(Instant.parse("2026-11-20T16:00:00Z").toEpochMilli(), db.alarms().all().single().triggerAt)
        repo.complete(t.id)
        scheduler.reconcile()
        assertTrue(db.alarms().all().isEmpty())
    }

    @Test
    fun `firing posts a notification that hides its content on the lock screen`() = runTest {
        val t = repo.addTask(TaskDraft("Private thing", dueDate = day("2026-11-19"), dueMinute = 6 * 60, reminders = listOf(ReminderSpec.Before(0))))
        val r = db.reminders().all().single()
        time.instant = Instant.parse("2026-11-19T11:00:00Z") // 06:00 EST
        scheduler.fire(r.id)
        val n = notifications.allNotifications.single()
        assertEquals("Private thing", n.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(Notification.VISIBILITY_PRIVATE, n.visibility)
        assertEquals("Telos", n.publicVersion.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(3, n.actions.size)
        // On time, so it rings out loud (a missed one is posted quietly).
        assertEquals(Notification.PRIORITY_HIGH, n.priority)
        // Marked as fired: it won't ring again for the same moment.
        assertNotNull(repo.reminder(r.id)!!.lastFiredFor)
        scheduler.reconcile()
        assertEquals(1, notifications.allNotifications.size)
        assertEquals(t.id, db.tasks().get(t.id)!!.id)
    }

    @Test
    fun `a reminder that couldn't be shown isn't lost, it arrives once notifications are allowed`() = runTest {
        notifications.setNotificationsEnabled(false)
        repo.addTask(TaskDraft("Call the bank", dueDate = day("2026-11-19"), dueMinute = 6 * 60, reminders = listOf(ReminderSpec.Before(0))))
        val r = db.reminders().all().single()
        time.instant = Instant.parse("2026-11-19T11:00:00Z") // 06:00 in New York, on time
        scheduler.fire(r.id)
        assertTrue(notifications.allNotifications.isEmpty())
        assertNull(repo.reminder(r.id)!!.lastFiredFor)

        // Allowed twenty minutes later: it arrives then, quietly, as a missed one, and only once.
        notifications.setNotificationsEnabled(true)
        time.advanceMinutes(20)
        scheduler.reconcile()
        assertEquals(Notification.PRIORITY_LOW, notifications.allNotifications.single().priority)
        assertNotNull(repo.reminder(r.id)!!.lastFiredFor)
        scheduler.reconcile()
        assertEquals(1, notifications.allNotifications.size)
    }

    @Test
    @Config(sdk = [35])
    fun `without the notification permission a reminder isn't marked as rung`() = runTest {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        repo.addTask(TaskDraft("Stretch", dueDate = day("2026-11-19"), dueMinute = 6 * 60, reminders = listOf(ReminderSpec.Before(0))))
        time.instant = Instant.parse("2026-11-19T11:00:00Z")
        scheduler.fire(db.reminders().all().single().id)
        assertNull(db.reminders().all().single().lastFiredFor)
        assertTrue(notifications.allNotifications.isEmpty())
    }

    @Test
    fun `cover titles stand in for the real title`() = runTest {
        val t = repo.addTask(TaskDraft("See Dr. Hale about results", dueDate = day("2026-11-19"), dueMinute = 6 * 60, reminders = listOf(ReminderSpec.Before(0))))
        repo.updateTask(repo.task(t.id)!!.copy(coverTitle = "Errand"))
        time.instant = Instant.parse("2026-11-19T11:00:00Z")
        scheduler.fire(db.reminders().all().single().id)
        assertEquals("Errand", notifications.allNotifications.single().extras.getString(Notification.EXTRA_TITLE))
    }

    @Test
    fun `snooze re-registers fifteen minutes later`() = runTest {
        repo.addTask(TaskDraft("Stretch", dueDate = day("2026-11-19"), dueMinute = 6 * 60, reminders = listOf(ReminderSpec.Before(0))))
        val r = db.reminders().all().single()
        time.instant = Instant.parse("2026-11-19T11:00:00Z")
        scheduler.fire(r.id)
        repo.snooze(r.id, time.now() + 15 * 60_000)
        scheduler.reconcile()
        assertEquals(Instant.parse("2026-11-19T11:15:00Z").toEpochMilli(), db.alarms().all().single().triggerAt)
    }

    @Test
    fun `a time-zone change re-plans floating reminders`() = runTest {
        repo.addTask(TaskDraft("Standup", dueDate = day("2026-11-20"), dueMinute = 9 * 60, reminders = listOf(ReminderSpec.Before(0))))
        scheduler.reconcile()
        assertEquals(Instant.parse("2026-11-20T14:00:00Z").toEpochMilli(), db.alarms().all().single().triggerAt)
        time.zoneId = ZoneId.of("Europe/Berlin")
        scheduler.reconcile()
        assertEquals(Instant.parse("2026-11-20T08:00:00Z").toEpochMilli(), db.alarms().all().single().triggerAt)
    }

    @Test
    fun `missed while off is delivered once on reconcile`() = runTest {
        time.instant = Instant.parse("2026-11-19T08:00:00Z") // 03:00 EST: set the night before
        repo.addTask(TaskDraft("Pills", dueDate = day("2026-11-19"), dueMinute = 4 * 60, reminders = listOf(ReminderSpec.Before(0))))
        time.instant = Instant.parse("2026-11-19T10:00:00Z")
        scheduler.reconcile() // 05:00 EST now; 04:00 was an hour ago, while the phone was off.
        assertEquals(Notification.PRIORITY_LOW, notifications.allNotifications.single().priority)
        assertEquals(1, notifications.allNotifications.size)
        scheduler.reconcile()
        assertEquals(1, notifications.allNotifications.size)
    }

    @Test
    fun `recurring task reminders ring again for the next occurrence`() = runTest {
        val rule = RecurrenceCodec.encode(Recurrence(Freq.DAILY, anchor = LocalDate.parse("2026-11-19")))
        val t = repo.addTask(TaskDraft("Walk", dueDate = day("2026-11-19"), dueMinute = 6 * 60, recurrence = rule,
            reminders = listOf(ReminderSpec.Before(0), ReminderSpec.At(day("2026-11-19"), 5 * 60))))
        time.instant = Instant.parse("2026-11-19T11:30:00Z")
        scheduler.reconcile()
        repo.complete(t.id)
        val at = db.reminders().all().first { it.atDate != null }
        assertEquals(day("2026-11-20"), at.atDate)
        assertNull(at.lastFiredFor)
        scheduler.reconcile()
        assertEquals(
            listOf(Instant.parse("2026-11-20T10:00:00Z"), Instant.parse("2026-11-20T11:00:00Z")).map { it.toEpochMilli() },
            db.alarms().all().map { it.triggerAt }.sorted(),
        )
    }

    @Test
    fun `a stale note's Complete doesn't complete the next occurrence`() = runTest {
        val rule = RecurrenceCodec.encode(Recurrence(Freq.DAILY, anchor = LocalDate.parse("2026-11-19")))
        val t = repo.addTask(TaskDraft("Walk", dueDate = day("2026-11-19"), dueMinute = 6 * 60, recurrence = rule,
            reminders = listOf(ReminderSpec.Before(0))))
        time.instant = Instant.parse("2026-11-19T11:30:00Z")
        scheduler.reconcile()
        assertEquals(1, notifications.allNotifications.size)
        // Completed in the app: the task moves to tomorrow, and the note is taken back.
        repo.complete(t.id)
        scheduler.reconcile()
        assertTrue(notifications.allNotifications.isEmpty())
        // The old note's button, pressed anyway, leaves tomorrow's walk alone.
        assertNull(repo.completeOccurrence(t.id, day("2026-11-19")))
        assertEquals(day("2026-11-20"), repo.task(t.id)!!.dueDate)
        assertEquals(1, db.completions().everything().size)
        // Tomorrow's note completes tomorrow's walk.
        assertNotNull(repo.completeOccurrence(t.id, day("2026-11-20")))
        assertEquals(day("2026-11-21"), repo.task(t.id)!!.dueDate)
    }

    @Test
    fun `completing a one-off task in the app takes its note back`() = runTest {
        time.instant = Instant.parse("2026-11-19T08:00:00Z")
        val t = repo.addTask(TaskDraft("Pills", dueDate = day("2026-11-19"), dueMinute = 4 * 60, reminders = listOf(ReminderSpec.Before(0))))
        time.instant = Instant.parse("2026-11-19T10:00:00Z")
        scheduler.reconcile()
        assertEquals(1, notifications.allNotifications.size)
        repo.complete(t.id)
        scheduler.reconcile()
        assertTrue(notifications.allNotifications.isEmpty())
    }

    @Test
    fun `boot, update, clock and zone changes reach the system receiver`() {
        val pm = shadowOf(app.packageManager)
        for (action in listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED)) {
            val receivers = app.packageManager.queryBroadcastReceivers(Intent(action).setPackage(app.packageName), 0)
            assertTrue(action, receivers.any { it.activityInfo.name.endsWith("SystemEventsReceiver") })
        }
        assertNotNull(pm)
    }

    // --- The morning Plan note ------------------------------------------------------------

    private val prefs = Prefs(app)

    private fun planAlarms() = alarms.scheduledAlarms.filter {
        shadowOf(it.operation).savedIntent.action == ReminderReceiver.ACTION_PLAN
    }

    private fun planNotes() = notifications.allNotifications.filter { it.channelId == Notifier.PLAN_CHANNEL }

    @Test
    fun `the morning note is off until chosen`() = runTest {
        prefs.update { copy(morningPlan = false, lastPlanNudge = null) }
        scheduler.reconcile()
        assertTrue(planAlarms().isEmpty())
    }

    @Test
    fun `the morning note rings at its time, once, and opens Plan`() = runTest {
        // 05:00 in New York; the note is set for 08:00 local, 13:00 UTC.
        prefs.update { copy(morningPlan = true, morningPlanMinute = 8 * 60, lastPlanNudge = null) }
        scheduler.reconcile()
        assertEquals(Instant.parse("2026-11-19T13:00:00Z").toEpochMilli(), planAlarms().single().triggerAtTime)

        time.instant = Instant.parse("2026-11-19T13:00:00Z")
        scheduler.reconcilePlan()
        val note = planNotes().single()
        assertEquals("Plan today", note.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("plan", shadowOf(note.contentIntent).savedIntent.getStringExtra(cc.toolcrate.telos.MainActivity.EXTRA_ROUTE))
        assertEquals(day("2026-11-19"), prefs.current().lastPlanNudge)
        assertEquals(Instant.parse("2026-11-20T13:00:00Z").toEpochMilli(), planAlarms().single().triggerAtTime)

        // Any later reconcile the same day stays quiet.
        app.getSystemService(NotificationManager::class.java).cancelAll()
        time.advanceMinutes(30)
        scheduler.reconcile()
        assertTrue(planNotes().isEmpty())
    }

    @Test
    fun `no note when today's Focus is already chosen`() = runTest {
        prefs.update { copy(morningPlan = true, morningPlanMinute = 8 * 60, lastPlanNudge = null) }
        repo.addTask(TaskDraft("Draft chapter three", focusOn = day("2026-11-19")))
        time.instant = Instant.parse("2026-11-19T13:05:00Z")
        scheduler.reconcilePlan()
        assertTrue(planNotes().isEmpty())
        assertEquals(Instant.parse("2026-11-20T13:00:00Z").toEpochMilli(), planAlarms().single().triggerAtTime)
    }

    @Test
    fun `switching it on after today's time starts tomorrow, without ringing now`() = runTest {
        time.instant = Instant.parse("2026-11-19T14:00:00Z") // 09:00 in New York
        prefs.update { copy(morningPlan = true, morningPlanMinute = 8 * 60, lastPlanNudge = null) }
        scheduler.reconcilePlan(settingsChanged = true)
        assertTrue(planNotes().isEmpty())
        assertEquals(Instant.parse("2026-11-20T13:00:00Z").toEpochMilli(), planAlarms().single().triggerAtTime)
        // A reboot later that morning doesn't bring it back.
        scheduler.reconcile()
        assertTrue(planNotes().isEmpty())
    }

    @Test
    fun `switching it off cancels the alarm`() = runTest {
        prefs.update { copy(morningPlan = true, lastPlanNudge = null) }
        scheduler.reconcilePlan(settingsChanged = true)
        assertEquals(1, planAlarms().size)
        prefs.update { copy(morningPlan = false) }
        scheduler.reconcilePlan(settingsChanged = true)
        assertTrue(planAlarms().isEmpty())
    }
}
