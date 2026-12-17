package cc.toolcrate.telos.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The cover on opening is off until the person turns it on (docs/family-look.md). */
@RunWith(AndroidJUnit4::class)
class CoverDefaultTest {
    @Test fun coverIsOffUntilChosen() = runTest {
        assertFalse(Settings().coverAtStart)
        val prefs = Prefs(ApplicationProvider.getApplicationContext())
        assertFalse(prefs.settings.first().coverAtStart)
        prefs.update { copy(coverAtStart = true) }
        assertTrue(prefs.settings.first().coverAtStart)
    }
}
