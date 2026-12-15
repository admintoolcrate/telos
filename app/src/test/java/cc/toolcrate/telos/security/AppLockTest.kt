package cc.toolcrate.telos.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cc.toolcrate.telos.data.FakeTime
import cc.toolcrate.telos.data.Prefs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLockTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = Prefs(ctx)
    private val time = FakeTime()

    @Test
    fun `off means never locked`() = runTest {
        val lock = AppLock(ctx, prefs, time)
        lock.onForeground()
        assertFalse(lock.locked.value)
    }

    @Test
    fun `locks on start and after the timeout, not on a quick switch`() = runTest {
        prefs.update { copy(appLock = true, lockTimeoutSeconds = 60) }
        val lock = AppLock(ctx, prefs, time)
        lock.setPin("2468")
        lock.onForeground()
        assertTrue(lock.locked.value)
        lock.unlock()
        lock.onBackground(); time.advanceMinutes(0); lock.onForeground()
        assertFalse(lock.locked.value)
        lock.onBackground(); time.advanceMinutes(2); lock.onForeground()
        assertTrue(lock.locked.value)
    }

    @Test
    fun `an old 30-minute timeout reads as 5 minutes`() = runTest {
        prefs.update { copy(appLock = true, lockTimeoutSeconds = 1800) }
        assertEquals(300, prefs.current().lockTimeoutSeconds)
        val lock = AppLock(ctx, prefs, time)
        lock.setPin("2468")
        lock.onForeground(); lock.unlock()
        lock.onBackground(); time.advanceMinutes(6); lock.onForeground()
        assertTrue(lock.locked.value)
    }

    @Test
    fun `with nothing to unlock with, it never locks`() = runTest {
        prefs.update { copy(appLock = true, lockTimeoutSeconds = 0) }
        // A phone with no screen lock or biometrics.
        val lock = object : AppLock(ctx, prefs, time) { override fun deviceCanAuthenticate() = false }
        lock.clearPin()
        lock.onForeground()
        assertFalse(lock.locked.value)
        // A PIN gives it something to ask for.
        lock.setPin("2468")
        lock.lockNow()
        lock.onBackground(); lock.onForeground()
        assertTrue(lock.locked.value)
        lock.clearPin()
        lock.onBackground(); lock.onForeground()
        assertFalse(lock.locked.value)
    }

    @Test
    fun `widgets hide only with the app lock on`() = runTest {
        prefs.update { copy(appLock = false, hideWidgets = true) }
        assertFalse(cc.toolcrate.telos.widget.widgetsHidden(prefs.current()))
        prefs.update { copy(appLock = true) }
        assertTrue(prefs.current().hideWidgets)
        assertTrue(cc.toolcrate.telos.widget.widgetsHidden(prefs.current()))
    }

    @Test
    fun `PIN unlocks, wrong guesses slow down`() = runTest {
        val lock = AppLock(ctx, prefs, time)
        lock.setPin("2468")
        assertTrue(lock.hasPin())
        repeat(4) { assertEquals(PinResult.Wrong, lock.checkPin("0000")) }
        assertTrue(lock.checkPin("0000") is PinResult.Wait)
        // Even the right PIN waits during the pause.
        assertTrue(lock.checkPin("2468") is PinResult.Wait)
        time.advanceMinutes(1)
        assertEquals(PinResult.Ok, lock.checkPin("2468"))
        assertFalse(lock.locked.value)
    }

    @Test
    fun `setting the clock back while away locks instead of skipping the timeout`() = runTest {
        prefs.update { copy(appLock = true, lockTimeoutSeconds = 60) }
        val lock = object : AppLock(ctx, prefs, time) { override fun deviceCanAuthenticate() = true }
        lock.onForeground(); lock.unlock()
        lock.onBackground()
        time.instant = time.instant.minusSeconds(24 * 60 * 60)
        lock.onForeground()
        assertTrue(lock.locked.value)
    }

    @Test
    fun `setting the clock back never stretches the pause`() = runTest {
        val lock = AppLock(ctx, prefs, time)
        lock.setPin("2468")
        repeat(5) { lock.checkPin("0000") }
        // The phone's clock jumps back a year: the pause stays at most its own length.
        time.instant = time.instant.minusSeconds(365L * 24 * 60 * 60)
        val wait = lock.checkPin("2468")
        assertTrue(wait is PinResult.Wait && wait.millis <= 30_000)
    }
}
