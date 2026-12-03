package app.airctl

import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.runtime.LaunchedEffect
import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarHost
import app.airctl.ui.HomeScreen
import app.airctl.ui.LocalSnackbar
import app.airctl.ui.Page
import app.airctl.ui.SettingsPages
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.airctl.ui.ConsoleScreen
import app.airctl.ui.PermissionScreen
import app.airctl.ui.ErrorOverlay
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box

class MainActivity : ComponentActivity() {
    private val vm by lazy { earbuds }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // After an app update the service is gone although the user enabled it
        if (vm.state.value.background) EarbudsService.start(this)
        setContent {
            val ctx = LocalContext.current
            val state by vm.state.collectAsStateWithLifecycle()
            // Visible battery notification needs the permission; the service itself runs without it
            val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) vm.setShowNotification(true)
            }
            val onNotificationChange: (Boolean) -> Unit = { on ->
                if (on) notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.setShowNotification(false)
            }
            val onBackgroundChange: (Boolean) -> Unit = { on ->
                vm.setBackground(on)
                if (on) EarbudsService.start(this) else EarbudsService.stop(this)
            }
            // Re-check permission, Bluetooth on/off and bonded devices whenever the user comes back
            // BLE advertisements only while the app is visible (like the official app)
            val scanPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.startScan() }
            LifecycleResumeEffect(Unit) {
                vm.refresh()
                vm.startScan()
                onPauseOrDispose { vm.stopScan() }
            }
            // Installs from before: ask once for the scan permission (same "Nearby devices" group, usually no dialog)
            LaunchedEffect(state.hasPermission) {
                val prefs = Prefs.of(this@MainActivity)
                if (state.hasPermission && !prefs.getBoolean(Prefs.SCAN_ASKED, false) &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED
                ) {
                    prefs.edit().putBoolean(Prefs.SCAN_ASKED, true).apply()
                    scanPermission.launch(Manifest.permission.BLUETOOTH_SCAN)
                }
            }
            app.airctl.ui.AirTheme {
                var page by rememberSaveable { mutableStateOf(Page.Home) }
                val homeScroll = rememberScrollState()
                BackHandler(enabled = page != Page.Home) { page = page.parent ?: Page.Home }
                Box(Modifier.fillMaxSize()) {
                    Scaffold(Modifier.fillMaxSize(), snackbarHost = { SnackbarHost(LocalSnackbar.current) }) { inner ->
                        if (!state.hasPermission) PermissionScreen(inner, onResult = vm::refresh)
                        // Subpages slide in from the right and back out to the right, so forward and back read as such
                        else AnimatedContent(
                            page,
                            transitionSpec = {
                                val dir = if (targetState.depth >= initialState.depth) 1 else -1
                                (slideInHorizontally(tween(200)) { dir * it / 6 } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(200)) { -dir * it / 6 } + fadeOut(tween(120)))
                            },
                            label = "page",
                        ) { p ->
                            when (p) {
                                Page.Home -> HomeScreen(state, vm, inner, homeScroll) { page = it }
                                Page.Debug -> ConsoleScreen(
                                    state = state,
                                    vm = vm,
                                    contentPadding = inner,
                                    onShareLog = {
                                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, vm.logText())
                                        startActivity(Intent.createChooser(send, getString(R.string.main_share_log)))
                                    },
                                )
                                else -> SettingsPages(p, state, vm, inner, { page = it }, onBackgroundChange, onNotificationChange)
                            }
                        }
                    }
                    ErrorOverlay(state, vm, Modifier.align(Alignment.TopCenter).statusBarsPadding())
                }
            }
        }
    }
}
