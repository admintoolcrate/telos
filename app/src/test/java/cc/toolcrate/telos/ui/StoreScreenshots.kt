package cc.toolcrate.telos.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import cc.toolcrate.telos.data.FakeTime
import cc.toolcrate.telos.data.Settings
import cc.toolcrate.telos.data.testAppViewModel
import cc.toolcrate.telos.domain.model.Completion
import cc.toolcrate.telos.domain.model.Goal
import cc.toolcrate.telos.domain.model.GoalKind
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.model.Task
import cc.toolcrate.telos.domain.views.Index
import cc.toolcrate.telos.ui.goals.GoalsScreen
import cc.toolcrate.telos.ui.screens.InboxScreen
import cc.toolcrate.telos.ui.screens.Nav
import cc.toolcrate.telos.ui.screens.SelectionHandle
import cc.toolcrate.telos.ui.screens.TodayScreen
import cc.toolcrate.telos.ui.theme.LocalPaper
import cc.toolcrate.telos.ui.theme.TelosTheme
import cc.toolcrate.telos.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Draws the Play Store screenshots (1080 × 1920) to app/build/store-screenshots/, from a fixed
 * day and a small, plausible set of tasks. Copy them to docs/play-store/screenshots/ when the
 * design changes, and check the alt text and captions in docs/index.html still fit. Dark first, as
 * the family's store pages are (docs/family-look.md).
 * It asserts nothing.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class StoreScreenshots {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** A Friday. */
    private val today = LocalDate.of(2026, 11, 20)
    private val day = today.toEpochDay()
    private val time = FakeTime(today.atTime(8, 0).toInstant(ZoneOffset.UTC))
    private fun ms(d: LocalDate) = d.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun t(
        id: String, title: String, due: Long? = null, project: String = Project.INBOX_ID, goal: String? = null,
        important: Boolean = false, focus: Boolean = false, estimate: Int? = null, minute: Int? = null,
        waitingOn: String? = null, waitingUntil: Long? = null, done: LocalDate? = null,
    ) = Task(
        id = id, title = title, dueDate = due, dueMinute = minute, projectId = project, goalId = goal, important = important,
        focusOn = if (focus) day else null, estimateMinutes = estimate, waitingOn = waitingOn, waitingUntil = waitingUntil,
        completedAt = done?.let(::ms), orderKey = id, createdAt = 0, updatedAt = 0, deviceId = "d",
    )

    private val state = AppState(
        Index(Snapshot(
            projects = listOf(
                Project(Project.INBOX_ID, "Inbox", orderKey = "0", isInbox = true, createdAt = 0, updatedAt = 0, deviceId = "d"),
                Project("w", "The book", goalId = "g", orderKey = "1", createdAt = 0, updatedAt = 0, deviceId = "d"),
                Project("h", "Home", orderKey = "2", createdAt = 0, updatedAt = 0, deviceId = "d"),
            ),
            goals = listOf(
                Goal("g", "Finish the book", why = "Because it matters to me", targetDate = LocalDate.of(2027, 3, 31).toEpochDay(), orderKey = "a", createdAt = 0, updatedAt = 0, deviceId = "d"),
                Goal("r", "Run twice a week", why = "To sleep better", kind = GoalKind.ONGOING, orderKey = "b", createdAt = 0, updatedAt = 0, deviceId = "d"),
            ),
            tasks = listOf(
                t("a", "Reply to Sam", day - 1),
                t("b", "Draft chapter three", day, project = "w", goal = "g", focus = true, estimate = 120),
                t("c", "Call the plumber", day, project = "h", important = true, focus = true, estimate = 15, minute = 9 * 60 + 30),
                t("d", "Walk before work", day, estimate = 30),
                t("e", "Quote for the kitchen", project = "h", waitingOn = "Alex", waitingUntil = day),
                t("f", "Read the edits", day + 2, project = "w", goal = "g"),
                t("g1", "Outline chapter two", project = "w", goal = "g", done = today.minusDays(9)),
                t("run", "Run", project = "h", goal = "r"),
                t("i1", "Buy stamps"),
                t("i2", "Book the dentist"),
                t("i3", "Ideas for Mum's birthday"),
            ),
            completions = listOf(2L, 5L, 9L, 12L).map { ago ->
                Completion("run$ago", "run", completedAt = ms(today.minusDays(ago)), createdAt = 0, updatedAt = 0, deviceId = "d")
            },
        )),
        today, Settings(focusDay = day, focusMinutes = 150),
    )
    private val nav = Nav({}, {}, {}, {}, {}, {}, {}, {})
    private val sel = SelectionHandle(emptySet()) {}

    private fun draw(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            TelosTheme(mode = if (dark) ThemeMode.Dark else ThemeMode.Light) {
                Surface(Modifier.fillMaxSize(), color = LocalPaper.current.page) { content() }
            }
        }
        compose.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/store-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun today() = draw("1-today", true) { TodayScreen(state, testAppViewModel(time), nav, sel) }
    @Test fun inbox() = draw("2-inbox", false) { InboxScreen(state, testAppViewModel(time), nav, sel) }
    @Test fun goals() = draw("3-goals", false) { GoalsScreen(state, testAppViewModel(time), nav) }
    @Test fun todayLight() = draw("4-today-light", false) { TodayScreen(state, testAppViewModel(time), nav, sel) }
}
