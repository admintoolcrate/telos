package cc.toolcrate.telos.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import cc.toolcrate.telos.ui.theme.TelosTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h568dp")
class HeaderLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun compactHeaderKeepsBrandAndMetadataReadableAtDoubleText() {
        val status = "28:14 remaining"
        RuntimeEnvironment.setFontScale(2f)
        rule.setContent {
                TelosTheme {
                    AppHeader(TelosIdentity, meta = status) {
                        IconButton(onClick = {}) { Icon(Icons.Outlined.Settings, contentDescription = "Settings") }
                    }
                }
        }
        val brand = rule.onNodeWithText("Telos", useUnmergedTree = true)
        val meta = rule.onNodeWithText(status, useUnmergedTree = true)
        brand.assertIsDisplayed()
        meta.assertIsDisplayed()
        rule.onNodeWithContentDescription("Settings").assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        brand.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertFalse("Brand layout overflow: ${layouts.single()}", layouts.single().isLineEllipsized(0))
        assertTrue(layouts.single().lineCount == 1)
        assertTrue(meta.fetchSemanticsNode().boundsInRoot.top >= brand.fetchSemanticsNode().boundsInRoot.bottom)
    }
}
