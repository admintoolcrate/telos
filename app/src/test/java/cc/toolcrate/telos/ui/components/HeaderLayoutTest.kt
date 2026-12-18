package cc.toolcrate.telos.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import cc.toolcrate.telos.ui.theme.TelosTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h568dp")
class HeaderLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun compactHeaderKeepsBrandAndMetadataReadableAtDoubleText() {
        val status = "28:14 remaining"
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                TelosTheme {
                    AppHeader(TelosIdentity, meta = status) {
                        TextButton(onClick = {}) { Text("Edit") }
                    }
                }
            }
        }
        val brand = rule.onNodeWithText("Telos", useUnmergedTree = true)
        val meta = rule.onNodeWithText(status, useUnmergedTree = true)
        brand.assertIsDisplayed()
        meta.assertIsDisplayed()
        rule.onNodeWithText("Edit").assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        brand.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertFalse(layouts.single().hasVisualOverflow)
        assertTrue(meta.fetchSemanticsNode().boundsInRoot.top >= brand.fetchSemanticsNode().boundsInRoot.bottom)
    }
}
