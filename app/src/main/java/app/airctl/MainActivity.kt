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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.airctl.ui.ConsoleScreen
import app.airctl.ui.ControlScreen
import app.airctl.ui.StatusHeader

class MainActivity : ComponentActivity() {
    private val vm by lazy { earbuds }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // After an app update the service is gone although the user enabled it
        if (vm.state.value.background) EarbudsService.start(this)
        setContent {
            val ctx = LocalContext.current
            val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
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
            MaterialTheme(colorScheme = scheme) {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                Scaffold(
                    Modifier.fillMaxSize(),
                    topBar = {
                        Column(Modifier.background(MaterialTheme.colorScheme.surface).statusBarsPadding()) {
                            PrimaryTabRow(selectedTabIndex = tab) {
                                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Steuerung") })
                                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Debug") })
                            }
                            StatusHeader(state, vm) { permission.launch(Manifest.permission.BLUETOOTH_CONNECT) }
                        }
                    },
                ) { inner ->
                    when {
                        !state.hasPermission -> Unit
                        tab == 0 -> ControlScreen(state, vm, inner, onBackgroundChange, onNotificationChange)
                        else -> ConsoleScreen(
                            state = state,
                            vm = vm,
                            contentPadding = inner,
                            onShareLog = {
                                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, vm.logText())
                                startActivity(Intent.createChooser(send, "Log teilen"))
                            },
                        )
                    }
                }
            }
        }
    }
}
