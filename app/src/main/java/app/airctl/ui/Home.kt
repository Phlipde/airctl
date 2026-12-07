package app.airctl.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.provider.Settings
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.airctl.BatteryHistory
import app.airctl.Earbuds
import app.airctl.R
import app.airctl.UiState
import app.airctl.airApp
import app.airctl.belongsTo
import app.airctl.setAnc
import app.airctl.setEq
import app.airctl.switchDevice
import app.airctl.transport.LinkState

/**
 * Everything used daily on one page; the rest is behind the gear. The picture keeps its space and the page
 * scrolls, so parts that come and go with the connection never move what is above them.
 */
@Composable
fun HomeScreen(state: UiState, vm: Earbuds, contentPadding: PaddingValues, scroll: ScrollState, onPage: (Page) -> Unit) {
    val e = state.wanted
    val on = state.connected
    // Controls stay while a reconnect runs (short RFCOMM drops), so they do not blink out and in
    var shown by remember { mutableStateOf(on) }
    if (on || !state.busy) shown = on
    BoxWithConstraints(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        val small = (maxHeight * 0.22f).coerceIn(72.dp, 200.dp)
        val large = small * 1.35f // more would cut off a loose bud at the edge
        // Scrolling first shrinks the picture with the title held in place, then everything scrolls
        fun GraphicsLayerScope.shrunk() = minOf(scroll.value.toFloat(), (large - small).toPx())
        val bottom = contentPadding.calculateBottomPadding() + 16.dp
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (shown) bottom else 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.graphicsLayer { translationY = shrunk() }) { Header(state) { onPage(Page.Settings) } }
                HeroImage(
                    state.shown, state.live,
                    Modifier.height(large).graphicsLayer {
                        scaleX = 1 - shrunk() / large.toPx()
                        scaleY = scaleX
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }.alpha(if (state.live || shown) 1f else 0.55f),
                )
                if (state.live || shown) BatteryRow(state.shown, state.caseReading) else LastBattery()
                if (shown) {
                    if (on && !vm.demo) NoAudioCard(state)
                    if (e.anc != null) SectionCard(stringResource(R.string.home_noise)) { NoiseControls(e, on, vm::setAnc) }
                    if (e.eqPreset != null) SoundCard(e, on, vm::setEq) { onPage(Page.Equalizer) }
                    if (e.devices.isNotEmpty()) HomeDevicesCard(state, vm::switchDevice) { onPage(Page.Devices) }
                } else {
                    LastSeenCard()
                }
            }
            if (!shown) Connect(state, vm, Modifier.padding(start = 16.dp, end = 16.dp, bottom = bottom))
        }
    }
}

@Composable
private fun Header(state: UiState, onSettings: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    val res = LocalResources.current
    Column(Modifier.weight(1f)) {
        Text(
            state.earbudsName ?: stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        val color by animateColorAsState(if (state.connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, tween(150), label = "status")
        val devices = state.earbuds.devices.count { it.isConnected }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Text(
                res.linkLabel(state.link) + if (state.connected && devices > 1) " · " + pluralStringResource(R.plurals.main_devices_count, devices, devices) else "",
                style = MaterialTheme.typography.bodyMedium,
                color = color,
            )
        }
    }
    FilledTonalIconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
        Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.home_settings))
    }
}

/** The one thing to do while disconnected: connect, or first remove what is in the way of it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Connect(state: UiState, vm: Earbuds, modifier: Modifier) {
    val ctx = LocalContext.current
    val enableBluetooth = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refresh() }
    val failed = state.link is LinkState.Failed
    val (label, hint) = when {
        state.bluetoothOff -> R.string.home_bt_on to R.string.home_bt_off
        state.selected == null -> R.string.home_bt_settings to R.string.home_not_paired
        failed -> R.string.main_retry to R.string.home_failed
        else -> R.string.main_connect to R.string.home_connect_hint
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(if (state.busy) R.string.home_connect_hint else hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = if (failed) TextAlign.Start else TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Button(
            onClick = {
                when {
                    state.busy -> Unit
                    state.bluetoothOff -> enableBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                    state.selected == null -> ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    else -> vm.connect()
                }
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            if (state.busy) LoadingIndicator(Modifier.padding(end = 12.dp).size(32.dp), color = MaterialTheme.colorScheme.onPrimary)
            Text(stringResource(if (state.busy) R.string.link_connecting else label), style = MaterialTheme.typography.titleMedium)
        }
        // The official app takes the control connection; its app info page has "Force stop"
        val libratone = remember { runCatching { ctx.packageManager.getPackageInfo(LIBRATONE, 0) }.isSuccess }
        if (failed && libratone) TextButton(onClick = {
            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", LIBRATONE, null)))
        }) { Text(stringResource(R.string.home_stop_libratone)) }
    }
}

private const val LIBRATONE = "com.libratone"

/** Android alone opens the audio connection; without it the app works, but music plays elsewhere. */
@Composable
private fun NoAudioCard(state: UiState) {
    val ctx = LocalContext.current
    val device = state.selected ?: return
    val audio = remember { ctx.getSystemService(AudioManager::class.java) }
    fun here() = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.belongsTo(device) }
    var playsHere by remember(device) { mutableStateOf(here()) }
    DisposableEffect(device) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<AudioDeviceInfo>) { playsHere = here() }
            override fun onAudioDevicesRemoved(removed: Array<AudioDeviceInfo>) { playsHere = here() }
        }
        audio.registerAudioDeviceCallback(callback, null)
        onDispose { audio.unregisterAudioDeviceCallback(callback) }
    }
    if (!playsHere) SectionCard(stringResource(R.string.home_no_audio)) {
        Text(stringResource(R.string.home_no_audio_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }) { Text(stringResource(R.string.home_bt_settings)) }
    }
}

/** Last stored levels where the live ones stand otherwise, muted and with their age. */
@Composable
private fun LastBattery() {
    val history = LocalContext.current.airApp.batteryHistory
    val last = remember { history.load(System.currentTimeMillis() - BatteryHistory.KEEP_MS).lastOrNull() } ?: return
    val res = LocalResources.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            BatteryValue(res.side("L"), last.left, Modifier.weight(1f), null, stale = true)
            BatteryValue(stringResource(R.string.case_label), last.case, Modifier.weight(1f), null, stale = true)
            BatteryValue(res.side("R"), last.right, Modifier.weight(1f), null, stale = true)
        }
        Text(
            stringResource(R.string.home_last_battery, res.ageText(last.time, System.currentTimeMillis())),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The user's own name for the earbuds (only in this app), else the Bluetooth name without the brand. */
internal val UiState.earbudsName get() = selected?.let { deviceMeta[it.address]?.alias ?: it.name.removePrefix("Libratone ") }
