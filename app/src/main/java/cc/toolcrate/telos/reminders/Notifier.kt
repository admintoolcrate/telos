package cc.toolcrate.telos.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cc.toolcrate.telos.MainActivity
import cc.toolcrate.telos.R
import cc.toolcrate.telos.data.Prefs
import cc.toolcrate.telos.data.TimeSource
import cc.toolcrate.telos.domain.model.Task
import cc.toolcrate.telos.ui.Format
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Reminder notifications. On the lock screen they can show only "Telos · 1 reminder". */
@Singleton
class Notifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: Prefs,
    private val time: TimeSource,
) {
    fun createChannels() {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(PLAN_CHANNEL, "Morning plan", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A note each morning to choose today's Focus"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Reminders you set on tasks"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
            }
        )
    }

    /** Whether a note would be seen: the permission (Android 13+) and notifications not switched off for Telos. */
    fun canPost(): Boolean = (
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Posts a reminder. False when it couldn't be shown, so it isn't counted as delivered. */
    suspend fun show(task: Task, reminderId: String, quiet: Boolean = false): Boolean {
        if (!canPost()) return false
        createChannels()
        val settings = prefs.current()
        // A private task shows its cover title everywhere outside the app.
        val title = task.coverTitle?.takeIf { it.isNotBlank() } ?: task.title
        val text = Format.due(task.dueDate, task.dueMinute, time.today()) ?: "Reminder"
        val id = notificationId(task.id)

        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TASK, task.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun action(action: String, label: String, code: Int) = NotificationCompat.Action(
            0, label,
            PendingIntent.getBroadcast(
                context, id * 8 + code,
                Intent(context, ReminderReceiver::class.java).setAction(action)
                    .setData(android.net.Uri.fromParts("telos", "task/${task.id}", null))
                    .putExtra(ReminderReceiver.EXTRA_REMINDER, reminderId).putExtra(ReminderReceiver.EXTRA_TASK, task.id)
                    // The occurrence this note is about: a repeating task may have moved on since.
                    .putExtra(ReminderReceiver.EXTRA_DUE, task.dueDate ?: NO_DUE),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )

        val publicVersion = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Telos")
            .setContentText("1 reminder")
            .build()

        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addExtras(android.os.Bundle().apply { putLong(EXTRA_SHOWN_DUE, task.dueDate ?: NO_DUE) })
            .setPriority(if (quiet) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(quiet)
            .setSilent(quiet)
            .setVisibility(if (settings.hideOnLockScreen) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .apply { if (settings.hideOnLockScreen) setPublicVersion(publicVersion) }
            .addAction(action(ReminderReceiver.ACTION_COMPLETE, "Complete", 1))
            .addAction(action(ReminderReceiver.ACTION_SNOOZE_15, "15 min", 2))
            .addAction(action(ReminderReceiver.ACTION_SNOOZE_60, "1 hour", 3))
            .build()
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(id, n)
        return true
    }

    /** The morning note. Says nothing about any task, so it's the same on the lock screen. */
    fun showPlan() {
        if (!canPost()) return
        createChannels()
        val open = PendingIntent.getActivity(
            context, PLAN_ID,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, "plan")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, PLAN_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Plan today")
            .setContentText("Choose a few tasks to focus on.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(PLAN_ID, n)
    }

    fun cancel(taskId: String) = NotificationManagerCompat.from(context).cancel(notificationId(taskId))

    /**
     * Takes back notes that no longer apply: the task was completed, trashed or moved to another
     * day in the app. [focusChosen] also takes back the morning note.
     */
    fun dismissStale(tasks: List<Task>, focusChosen: Boolean) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val shown = runCatching { nm.activeNotifications.toList() }.getOrDefault(emptyList())
        if (shown.isEmpty()) return
        val active = shown.map { it.id }.toSet()
        val dueShown = shown.associate { it.id to it.notification.extras.getLong(EXTRA_SHOWN_DUE, NO_DUE) }
        if (focusChosen && PLAN_ID in active) nm.cancel(PLAN_ID)
        tasks.forEach { t ->
            val id = notificationId(t.id)
            if (id !in active) return@forEach
            val gone = t.completedAt != null || t.trashedAt != null || t.deletedAt != null
            val moved = dueShown[id] != (t.dueDate ?: NO_DUE)
            if (gone || moved) nm.cancel(id)
        }
    }

    companion object {
        const val CHANNEL = "reminders"
        const val PLAN_CHANNEL = "plan"
        /** Outside the range task notifications use (masked to 28 bits). */
        const val PLAN_ID = 0x50000000
        const val NO_DUE = Long.MIN_VALUE
        private const val EXTRA_SHOWN_DUE = "cc.toolcrate.telos.due"
        fun notificationId(taskId: String) = taskId.hashCode() and 0x0FFFFFFF
    }
}
