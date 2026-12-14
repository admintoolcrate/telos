package cc.toolcrate.telos.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import cc.toolcrate.telos.data.testAppViewModel
import cc.toolcrate.telos.domain.model.TaskDraft
import cc.toolcrate.telos.ui.theme.TelosTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Notifications, widgets and shortcuts open the right screen, also when the app is already open. */
@RunWith(AndroidJUnit4::class)
@org.robolectric.annotation.Config(qualifiers = "w411dp-h891dp")
class DeepLinkTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val vm = testAppViewModel()

    @Test
    fun `links open Plan and a task, once each, while the app is open`() {
        val task = runBlocking { vm.repo.ensureInbox(); vm.repo.addTask(TaskDraft("Renew passport")) }
        var link by mutableStateOf<DeepLink?>(DeepLink(route = "plan", seq = 1))
        compose.setContent {
            TelosTheme { TelosRoot(vm, link = link, onLinkHandled = { link = null }) }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Pick up to", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        assertNull(link)

        // A reminder tapped while Plan is open opens its task on top.
        link = DeepLink(task = task.id, seq = 2)
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Renew passport").fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        assertNull(link)

        // The morning note again, from the task screen.
        link = DeepLink(route = "plan", seq = 3)
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Pick up to", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Pick up to", substring = true).assertExists()
    }
}
