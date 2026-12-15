package cc.toolcrate.telos.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import cc.toolcrate.telos.ui.screens.PlanScreen
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cc.toolcrate.telos.data.Settings
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.model.Task
import cc.toolcrate.telos.domain.views.Index
import cc.toolcrate.telos.ui.screens.Nav
import cc.toolcrate.telos.ui.screens.SelectionHandle
import cc.toolcrate.telos.ui.screens.TodayScreen
import cc.toolcrate.telos.ui.theme.TelosTheme
import cc.toolcrate.telos.data.FakeTime
import cc.toolcrate.telos.data.Prefs
import cc.toolcrate.telos.data.testRepository
import cc.toolcrate.telos.data.testAppViewModel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
// A phone-sized screen: the cover sits above the list, as on a real phone.
@org.robolectric.annotation.Config(qualifiers = "w411dp-h891dp")
class TodayScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.parse("2026-11-19")

    private fun task(id: String, title: String, due: LocalDate, p: Int = 4) = Task(
        id = id, title = title, dueDate = due.toEpochDay(), important = p == 1, orderKey = id,
        createdAt = 0, updatedAt = 0, deviceId = "d",
    )

    private val state = AppState(
        index = Index(
            Snapshot(
                projects = listOf(Project(Project.INBOX_ID, "Inbox", orderKey = "0", isInbox = true, createdAt = 0, updatedAt = 0, deviceId = "d")),
                tasks = listOf(task("a", "File taxes", today.minusDays(4), p = 1), task("b", "Water plants", today)),
            )
        ),
        today = today,
        settings = Settings(),
    )

    private val vm = testAppViewModel()
    private val nav = Nav({}, {}, {}, {}, {}, {}, {}, {})

    private fun show(fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TelosTheme { TodayScreen(state, vm, nav, SelectionHandle(emptySet()) {}) }
            }
        }
    }

    @Test
    fun `daily time survives a settings edit and can be cleared`() = kotlinx.coroutines.runBlocking {
        val day = today.toEpochDay()
        vm.prefs.update { copy(focusDay = day, focusMinutes = 90) }
        vm.prefs.update { copy(focusSize = 4) }
        val saved = vm.prefs.current()
        assertTrue(saved.availableOn(day) == 90)
        assertTrue(saved.availableOn(day + 1) == null)
        vm.prefs.update { copy(focusMinutes = null) }
        assertTrue(vm.prefs.current().availableOn(day) == null)
    }

    @Test
    fun `Plan counts only selected tasks and explains an overrun`() {
        val tasks = listOf(task("a", "Read", today).copy(estimateMinutes = 75), task("b", "Write", today))
        val plan = state.copy(index = Index(state.index.snapshot.copy(tasks = tasks)))
        compose.setContent { TelosTheme { PlanScreen(plan, vm, nav) } }
        val field = compose.onNode(hasSetTextAction())
        field.performTextReplacement("1441")
        compose.onNodeWithText("Done").assertIsNotEnabled()
        field.performTextReplacement("60")
        compose.onNodeWithText("Read").performClick()
        compose.onNodeWithContentDescription("1 hour 15 minutes planned · 1 hour available · 15 minutes over").assertIsDisplayed()
        compose.onNodeWithText("Write").performClick()
        compose.onNodeWithContentDescription("1 without estimates", substring = true).assertIsDisplayed()
        field.performTextReplacement("")
        compose.onNodeWithText("Done").assertIsEnabled()
        compose.onNodeWithContentDescription("1 hour 15 minutes planned · 1 without estimates").assertIsDisplayed()
    }

    @Test
    fun `Today counts Focus once and only uses this day's time`() {
        val d = today.toEpochDay()
        val settings = Settings(focusDay = d, focusMinutes = 90)
        assertTrue(settings.availableOn(d + 1) == null)
        val tasks = listOf(
            task("a", "Read", today).copy(focusOn = d, estimateMinutes = 60),
            task("b", "Write", today).copy(estimateMinutes = 30),
        )
        val planned = state.copy(index = Index(state.index.snapshot.copy(tasks = tasks)), settings = settings)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                TelosTheme { TodayScreen(planned, vm, nav, SelectionHandle(emptySet()) {}) }
            }
        }
        compose.onNodeWithContentDescription("1 hour planned · 1 hour 30 minutes available").assertIsDisplayed()
    }

    @Test
    fun `overdue work sits under a neutral Earlier heading`() {
        show()
        compose.onNodeWithText("The few").assertIsDisplayed()
        compose.onNodeWithText("Plan").assertIsDisplayed()
        compose.onNodeWithText("Earlier").assertIsDisplayed()
        compose.onNodeWithText("Move to today").assertIsDisplayed()
        // No guilt copy anywhere.
        for (word in listOf("Overdue", "missed", "late")) {
            assertTrue(compose.onAllNodesWithText(word, substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        }
    }

    @Test
    fun `rows describe themselves to TalkBack with actions`() {
        show()
        val rows = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).fetchSemanticsNodes()
        assertTrue(rows.size >= 2)
        val descriptions = rows.flatMap { it.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } }
        assertTrue(descriptions.any { it.startsWith("File taxes") && "important" in it })
        val actions = rows.flatMap { r -> r.config[SemanticsActions.CustomActions].map { it.label } }.toSet()
        assertTrue(actions.toString(), listOf("Done", "Add to Focus", "Important", "Not important", "Move to Later").all { it in actions })
    }

    @Test
    fun `large text still shows the day`() {
        show(fontScale = 2f)
        compose.onNodeWithText("The few").assertIsDisplayed()
        // Rows further down are reached by scrolling; at least the first must be laid out.
        assertTrue(compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).fetchSemanticsNodes().isNotEmpty())
    }
}
