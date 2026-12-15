package cc.toolcrate.telos

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.lifecycle.lifecycleScope
import cc.toolcrate.telos.security.LockScreen
import kotlinx.coroutines.launch
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import cc.toolcrate.telos.ui.AppViewModel
import cc.toolcrate.telos.ui.TelosRoot
import cc.toolcrate.telos.ui.theme.TelosTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val vm: AppViewModel by viewModels()
    private var link by mutableStateOf<cc.toolcrate.telos.ui.DeepLink?>(null)
    private var links = 0
    private var startRoute: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            // A tab opens as the start screen; anything else opens on top of it.
            startRoute = intent?.getStringExtra(EXTRA_ROUTE)
            readIntent(intent)
        }
        val launched = cc.toolcrate.telos.ui.components.isLauncherStart(intent, savedInstanceState)
        setContent {
            val state by vm.state.collectAsState()
            TelosTheme(
                mode = state?.settings?.theme ?: cc.toolcrate.telos.ui.theme.ThemeMode.System,
                accent = state?.settings?.accent ?: cc.toolcrate.telos.ui.theme.Accent.HOME,
            ) {
                val locked by vm.lock.locked.collectAsState()
                val lockOn = state?.settings?.appLock == true
                // The app lock implies it: a locked app mustn't show in the app switcher.
                val secure = state?.settings?.let { it.secureScreen || it.appLock } == true
                androidx.compose.runtime.LaunchedEffect(secure) {
                    if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                androidx.compose.material3.Surface(color = cc.toolcrate.telos.ui.theme.LocalPaper.current.page) {
                  cc.toolcrate.telos.ui.components.CoverGate(
                    cc.toolcrate.telos.ui.components.TelosIdentity, launched, state?.settings?.coverAtStart,
                    cc.toolcrate.telos.ui.theme.LocalPaper.current.page,
                  ) {
                    when {
                        state == null -> {}
                        lockOn && locked -> LockScreen(vm.lock, this@MainActivity)
                        else -> TelosRoot(vm, startRoute = startRoute, link = link, onLinkHandled = { link = null })
                    }
                  }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { vm.lock.onForeground() }
    }

    override fun onStop() {
        super.onStop()
        // Turning the phone isn't leaving the app: "Immediately" mustn't lock on rotation.
        if (!isChangingConfigurations) vm.lock.onBackground()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent?) {
        intent ?: return
        val task = intent.getStringExtra(EXTRA_TASK)
        val route = intent.getStringExtra(EXTRA_ROUTE)
        if (task != null || route != null) link = cc.toolcrate.telos.ui.DeepLink(task, route, ++links)
    }

    companion object {
        const val EXTRA_TASK = "cc.toolcrate.telos.TASK"
        const val EXTRA_ROUTE = "cc.toolcrate.telos.ROUTE"
    }
}
