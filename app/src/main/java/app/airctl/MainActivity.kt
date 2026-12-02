package app.airctl

import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.togetherWith
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedContent
import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.airctl.ui.ConsoleScreen
import app.airctl.ui.AudioTab
import app.airctl.ui.BatteryTab
import app.airctl.ui.MorePage
import app.airctl.ui.PermissionScreen
import app.airctl.ui.MoreTab
import app.airctl.ui.OverviewTab
import app.airctl.ui.StatusHeader
import app.airctl.ui.ErrorOverlay
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import app.airctl.ui.Tab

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
                var tab by rememberSaveable { mutableStateOf(Tab.Overview) }
                var debug by rememberSaveable { mutableStateOf(false) }
                var morePage by rememberSaveable { mutableStateOf<MorePage?>(null) }
                // Back leaves the debug console first, then a Mehr subpage, then goes to the overview, then out of the app
                BackHandler(enabled = debug || morePage != null || tab != Tab.Overview) {
                    when {
                        debug -> debug = false
                        morePage != null && tab == Tab.More -> morePage = null
                        else -> { morePage = null; tab = Tab.Overview }
                    }
                }
                Box(Modifier.fillMaxSize()) {
                Scaffold(
                    Modifier.fillMaxSize(),
                    topBar = {
                        Column(Modifier.background(MaterialTheme.colorScheme.surface).statusBarsPadding()) {
                            // Connection line only on the overview: on the other tabs it repeated itself (user)
                            if (tab == Tab.Overview && !debug) StatusHeader(state, vm)
                        }
                    },
                    bottomBar = {
                        NavigationBar {
                            for (t in Tab.entries) {
                                NavigationBarItem(
                                    selected = tab == t,
                                    onClick = { tab = t; debug = false; morePage = null },
                                    icon = { Icon(painterResource(t.icon), contentDescription = null) },
                                    label = { Text(stringResource(t.label)) },
                                )
                            }
                        }
                    },
                ) { inner ->
                    val screen = when { !state.hasPermission -> SCREEN_PERMISSION; debug -> SCREEN_DEBUG; else -> tab.name }
                    // Tabs switch instantly like the system apps (user: the fade-through looked like a flicker)
                    AnimatedContent(screen, transitionSpec = { EnterTransition.None togetherWith ExitTransition.None }, label = "screen") { s ->
                    when (s) {
                        SCREEN_PERMISSION -> PermissionScreen(inner, onResult = vm::refresh)
                        SCREEN_DEBUG -> ConsoleScreen(
                            state = state,
                            vm = vm,
                            contentPadding = inner,
                            onShareLog = {
                                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, vm.logText())
                                startActivity(Intent.createChooser(send, getString(R.string.main_share_log)))
                            },
                        )
                        Tab.Overview.name -> OverviewTab(state, vm, inner, onOpenAudio = { tab = Tab.Audio })
                        Tab.Audio.name -> AudioTab(state, vm, inner)
                        Tab.Battery.name -> BatteryTab(state, vm, inner)
                        else -> MoreTab(state, vm, inner, morePage, { morePage = it }, onBackgroundChange, onNotificationChange, onOpenDebug = { debug = true })
                    }
                    }
                }
                ErrorOverlay(state, vm, Modifier.align(Alignment.TopCenter).statusBarsPadding())
                }
            }
        }
    }
}

private const val SCREEN_PERMISSION = "permission"
private const val SCREEN_DEBUG = "debug"
