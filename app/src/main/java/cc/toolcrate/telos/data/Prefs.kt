package cc.toolcrate.telos.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cc.toolcrate.telos.ui.theme.Accent
import cc.toolcrate.telos.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

private val Context.store: DataStore<Preferences> by preferencesDataStore("settings")

/** Device settings. Not synced, and not part of backups. */
data class Settings(
    val theme: ThemeMode = ThemeMode.System,
    /** The accent theme (docs/family-look.md): Mono until chosen. */
    val accent: Accent = Accent.Mono,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val startTab: String = "today",
    /** Minutes before the due time for new timed tasks; null = none. */
    val defaultReminder: Int? = null,
    val reduceMotion: Boolean = false,
    /** Notifications show "Telos · 1 reminder" on the lock screen instead of the task. */
    val hideOnLockScreen: Boolean = true,
    val appLock: Boolean = false,
    val lockTimeoutSeconds: Int = 60,
    val secureScreen: Boolean = false,
    /** With the app lock on: widgets say "Locked" and nothing else. */
    val hideWidgets: Boolean = false,
    /** Show cover titles inside the app too while the app is locked/unlocked. */
    val privateInApp: Boolean = false,
    val backupEnabled: Boolean = false,
    val driveEnabled: Boolean = false,
    val lastBackupAt: Long? = null,
    val lastReviewQuarter: String? = null,
    /** How many tasks Plan lets you pick for Focus. */
    val focusSize: Int = 3,
    /** Show the few quotations on Goals and the quarterly review. */
    val quotes: Boolean = true,
    /** Epoch day of the last weekly review. */
    val lastWeeklyReview: Long? = null,
    /** How see-through the widgets' background is, 0 to 100 percent, in steps of 10. */
    val widgetTransparency: Int = 0,
    /** Open on Telos's cover for a moment when started from the launcher. Off until chosen. */
    val coverAtStart: Boolean = false,
    /** A quiet note each morning to choose today's Focus. Off until chosen, like every reminder. */
    val morningPlan: Boolean = false,
    /** When the morning note comes, as minute of the day (wall clock, following the phone's zone). */
    val morningPlanMinute: Int = 8 * 60,
    /** Epoch day the morning note was last shown (or skipped on purpose), so it comes once a day. */
    val lastPlanNudge: Long? = null,
    val focusDay: Long? = null,
    val focusMinutes: Int? = null,
) {
    fun availableOn(day: Long): Int? = focusMinutes?.takeIf { focusDay == day }
}

@Singleton
class Prefs @Inject constructor(@ApplicationContext private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val weekStart = intPreferencesKey("weekStart")
        val startTab = stringPreferencesKey("startTab")
        val defaultReminder = intPreferencesKey("defaultReminder")
        val reduceMotion = booleanPreferencesKey("reduceMotion")
        val hideOnLockScreen = booleanPreferencesKey("hideOnLockScreen")
        val appLock = booleanPreferencesKey("appLock")
        val lockTimeout = intPreferencesKey("lockTimeout")
        val secureScreen = booleanPreferencesKey("secureScreen")
        val hideWidgets = booleanPreferencesKey("hideWidgets")
        val privateInApp = booleanPreferencesKey("privateInApp")
        val backupEnabled = booleanPreferencesKey("backupEnabled")
        val driveEnabled = booleanPreferencesKey("driveEnabled")
        val lastBackupAt = stringPreferencesKey("lastBackupAt")
        val lastReviewQuarter = stringPreferencesKey("lastReviewQuarter")
        val focusDay = androidx.datastore.preferences.core.longPreferencesKey("focusDay")
        val focusMinutes = intPreferencesKey("focusMinutes")
        val focusSize = intPreferencesKey("focusSize")
        val quotes = booleanPreferencesKey("quotes")
        val lastWeeklyReview = stringPreferencesKey("lastWeeklyReview")
        val widgetTransparency = intPreferencesKey("widgetTransparency")
        val coverAtStart = booleanPreferencesKey("coverAtStart")
        val morningPlan = booleanPreferencesKey("morningPlan")
        val morningPlanMinute = intPreferencesKey("morningPlanMinute")
        val lastPlanNudge = stringPreferencesKey("lastPlanNudge")
    }

    val settings: Flow<Settings> = context.store.data.map { it.toSettings() }

    suspend fun current(): Settings = settings.first()

    suspend fun update(change: Settings.() -> Settings) {
        context.store.edit { p ->
            val s = change(p.toSettings())
            p[K.theme] = s.theme.name
            p[K.accent] = s.accent.name
            p[K.widgetTransparency] = s.widgetTransparency.coerceIn(0, 100)
            p[K.coverAtStart] = s.coverAtStart
            p[K.morningPlan] = s.morningPlan
            p[K.morningPlanMinute] = s.morningPlanMinute.coerceIn(0, 24 * 60 - 1)
            if (s.lastPlanNudge != null) p[K.lastPlanNudge] = s.lastPlanNudge.toString() else p.remove(K.lastPlanNudge)
            p[K.weekStart] = s.weekStart.value
            p[K.startTab] = s.startTab
            p[K.defaultReminder] = s.defaultReminder ?: -1
            p[K.reduceMotion] = s.reduceMotion
            p[K.hideOnLockScreen] = s.hideOnLockScreen
            p[K.appLock] = s.appLock
            p[K.lockTimeout] = s.lockTimeoutSeconds
            p[K.secureScreen] = s.secureScreen
            p[K.hideWidgets] = s.hideWidgets
            p[K.privateInApp] = s.privateInApp
            p[K.backupEnabled] = s.backupEnabled
            p[K.driveEnabled] = s.driveEnabled
            if (s.lastBackupAt != null) p[K.lastBackupAt] = s.lastBackupAt.toString() else p.remove(K.lastBackupAt)
            if (s.lastReviewQuarter != null) p[K.lastReviewQuarter] = s.lastReviewQuarter else p.remove(K.lastReviewQuarter)
            if (s.focusDay != null && s.focusMinutes != null) {
                p[K.focusDay] = s.focusDay
                p[K.focusMinutes] = s.focusMinutes
            } else {
                p.remove(K.focusDay)
                p.remove(K.focusMinutes)
            }
            p[K.focusSize] = s.focusSize.coerceIn(1, 9)
            p[K.quotes] = s.quotes
            if (s.lastWeeklyReview != null) p[K.lastWeeklyReview] = s.lastWeeklyReview.toString() else p.remove(K.lastWeeklyReview)
        }
    }

    private fun Preferences.toSettings() = Settings(
        theme = this[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.System,
        accent = Accent.of(this[K.accent]),
        weekStart = this[K.weekStart]?.let { DayOfWeek.of(it) } ?: DayOfWeek.MONDAY,
        startTab = this[K.startTab] ?: "today",
        defaultReminder = this[K.defaultReminder]?.takeIf { it >= 0 },
        reduceMotion = this[K.reduceMotion] ?: false,
        hideOnLockScreen = this[K.hideOnLockScreen] ?: true,
        appLock = this[K.appLock] ?: false,
        // 30 minutes was once a choice; the family list stops at 5, so it reads as 5.
        lockTimeoutSeconds = (this[K.lockTimeout] ?: 60).coerceAtMost(300),
        secureScreen = this[K.secureScreen] ?: false,
        hideWidgets = this[K.hideWidgets] ?: false,
        privateInApp = this[K.privateInApp] ?: false,
        backupEnabled = this[K.backupEnabled] ?: false,
        driveEnabled = this[K.driveEnabled] ?: false,
        lastBackupAt = this[K.lastBackupAt]?.toLongOrNull(),
        lastReviewQuarter = this[K.lastReviewQuarter],
        focusDay = this[K.focusDay],
        focusMinutes = this[K.focusMinutes],
        focusSize = this[K.focusSize] ?: 3,
        quotes = this[K.quotes] ?: true,
        lastWeeklyReview = this[K.lastWeeklyReview]?.toLongOrNull(),
        widgetTransparency = (this[K.widgetTransparency] ?: 0).coerceIn(0, 100),
        coverAtStart = this[K.coverAtStart] ?: false,
        morningPlan = this[K.morningPlan] ?: false,
        morningPlanMinute = (this[K.morningPlanMinute] ?: 8 * 60).coerceIn(0, 24 * 60 - 1),
        lastPlanNudge = this[K.lastPlanNudge]?.toLongOrNull(),
    )
}
