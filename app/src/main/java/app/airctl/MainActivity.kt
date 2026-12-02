package app.airctl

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
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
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
            LifecycleResumeEffect(Unit) {
                vm.refresh()
                onPauseOrDispose { }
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
                            StatusHeader(state, vm) { permission.launch(Manifest.permission.BLUETOOTH_CONNECT) }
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
                    when {
                        !state.hasPermission -> Unit
                        debug -> ConsoleScreen(
                            state = state,
                            vm = vm,
                            contentPadding = inner,
                            onShareLog = {
                                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, vm.logText())
                                startActivity(Intent.createChooser(send, getString(R.string.main_share_log)))
                            },
                        )
                        tab == Tab.Overview -> OverviewTab(state, vm, inner, onOpenDevices = { morePage = MorePage.Devices; tab = Tab.More })
                        tab == Tab.Audio -> AudioTab(state, vm, inner)
                        tab == Tab.Battery -> BatteryTab(state, vm, inner)
                        else -> MoreTab(state, vm, inner, morePage, { morePage = it }, onBackgroundChange, onNotificationChange, onOpenDebug = { debug = true })
                    }
                }
                ErrorOverlay(state, vm, Modifier.align(Alignment.TopCenter).statusBarsPadding())
                }
            }
        }
    }
}
