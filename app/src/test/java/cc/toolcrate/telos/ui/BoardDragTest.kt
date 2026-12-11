package cc.toolcrate.telos.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import cc.toolcrate.telos.data.Settings
import cc.toolcrate.telos.data.testAppViewModel
import cc.toolcrate.telos.domain.model.TaskDraft
import cc.toolcrate.telos.domain.model.ViewMode
import cc.toolcrate.telos.domain.views.Index
import cc.toolcrate.telos.ui.screens.Nav
import cc.toolcrate.telos.ui.screens.ProjectScreen
import cc.toolcrate.telos.ui.screens.SelectionHandle
import cc.toolcrate.telos.ui.theme.TelosTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Dragging board cards: to another column, and to a place in the same column. */
@RunWith(AndroidJUnit4::class)
// Wide enough for two 290 dp columns side by side.
@Config(qualifiers = "w800dp-h900dp-mdpi")
class BoardDragTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val vm = testAppViewModel()
    private val nav = Nav({}, {}, {}, {}, {}, {}, {}, {})

    private data class Setup(val projectId: String, val todo: String, val doing: String, val ids: Map<String, String>)

    private fun setUp(): Setup = runBlocking {
        val repo = vm.repo
        repo.ensureInbox()
        val p = repo.addProject("Kitchen")
        repo.saveProject(p.copy(viewMode = ViewMode.BOARD))
        val todo = repo.addSection(p.id, "To do").id
        val doing = repo.addSection(p.id, "Doing").id
        val ids = listOf("Measure", "Order tiles", "Book fitter").associateWith { repo.addTask(TaskDraft(it, projectId = p.id, sectionId = todo)).id } +
            ("Strip paint" to repo.addTask(TaskDraft("Strip paint", projectId = p.id, sectionId = doing)).id)
        Setup(p.id, todo, doing, ids)
    }

    private fun show(s: Setup) {
        val snap = runBlocking { vm.repo.snapshot.first() }
        val state = AppState(Index(snap), LocalDate.parse("2026-11-19"), Settings())
        compose.setContent { TelosTheme { ProjectScreen(s.projectId, state, vm, nav, SelectionHandle(emptySet()) {}) } }
        compose.waitForIdle()
    }

    private fun sectionOrder(projectId: String, sectionId: String) = runBlocking {
        vm.repo.snapshot.first().tasks.filter { it.projectId == projectId && it.sectionId == sectionId }.sortedBy { it.orderKey }.map { it.title }
    }

    /**
     * Touches injected on the root, in screen coordinates, from the centre of a card's handle.
     * (Injecting on the handle itself would move the finger along with it as the board scrolls.)
     */
    private fun drag(taskId: String, gesture: androidx.compose.ui.test.TouchInjectionScope.(androidx.compose.ui.geometry.Offset) -> Unit) {
        val start = compose.onNodeWithTag("drag-$taskId", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { gesture(start) }
    }

    @Test
    fun `drag a card into the next column, below its card`() {
        val s = setUp()
        show(s)
        drag(s.ids.getValue("Order tiles")) { start ->
            down(start)
            // One column across (290 dp + 12 dp gap at mdpi), and well below the card already there.
            repeat(30) { moveBy(androidx.compose.ui.geometry.Offset(302f / 30, 200f / 30)) }
            up()
        }
        compose.waitForIdle()
        assertEquals(listOf("Measure", "Book fitter"), sectionOrder(s.projectId, s.todo))
        assertEquals(listOf("Strip paint", "Order tiles"), sectionOrder(s.projectId, s.doing))
    }

    @Test
    fun `drag a card up within its column`() {
        val s = setUp()
        show(s)
        drag(s.ids.getValue("Book fitter")) { start ->
            down(start)
            repeat(30) { moveBy(androidx.compose.ui.geometry.Offset(0f, -300f / 30)) }
            up()
        }
        compose.waitForIdle()
        assertEquals(listOf("Book fitter", "Measure", "Order tiles"), sectionOrder(s.projectId, s.todo))
    }

    @Test
    fun `drop into the empty No section column`() {
        val s = setUp()
        show(s)
        drag(s.ids.getValue("Measure")) { start ->
            down(start)
            repeat(30) { moveBy(androidx.compose.ui.geometry.Offset(-302f / 30, 0f)) }
            up()
        }
        compose.waitForIdle()
        val moved = runBlocking { vm.repo.snapshot.first().tasks.first { it.title == "Measure" } }
        assertEquals(null, moved.sectionId)
        assertEquals(s.projectId, moved.projectId)
    }

    @Test
    fun `TalkBack can move a card without dragging`() {
        val s = setUp()
        show(s)
        val node = compose.onNode(
            SemanticsMatcher("Measure's card") { n ->
                val actions = n.config.getOrNull(SemanticsActions.CustomActions).orEmpty()
                val words = (n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                    n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).joinToString(" ")
                actions.any { it.label == "Move to Doing" } && "Measure" in words
            },
            useUnmergedTree = false,
        )
        val action = node.fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Move to Doing" }
        compose.runOnIdle { action.action() }
        compose.waitForIdle()
        assertEquals(listOf("Strip paint", "Measure"), sectionOrder(s.projectId, s.doing))
    }
}
