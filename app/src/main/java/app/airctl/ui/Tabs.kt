package app.airctl.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.airctl.Earbuds
import app.airctl.EarbudsService
import app.airctl.R
import app.airctl.UiState
import app.airctl.protocol.shownName

/** The four bottom tabs (PRD 3.1). */
enum class Tab(val label: String, val icon: Int) {
    Overview("Übersicht", R.drawable.ic_tab_overview),
    Audio("Audio", R.drawable.ic_tab_audio),
    Battery("Akku", R.drawable.ic_tab_battery),
    More("Mehr", R.drawable.ic_tab_more),
}

@Composable
internal fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            content()
        }
    }
}

@Composable
private fun TabColumn(contentPadding: PaddingValues, content: LazyListScope.() -> Unit) = LazyColumn(
    contentPadding = contentPadding,
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.padding(horizontal = 16.dp),
    content = content,
)

/** Order fixed by the PRD: connection (header) → battery/status → sound mode → multipoint. */
@Composable
fun OverviewTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues, onOpenDevices: () -> Unit) {
    val e = state.earbuds
    val on = state.connected
    var sheet by rememberSaveable { mutableStateOf(false) }
    TabColumn(contentPadding) {
        item { BatteryCard(e, state.caseReading, on, vm::refreshBattery) }
        // Only with a connection: disabled controls are dead space; appended below, nothing above moves on connect
        if (on) item { AncCard(e, on, vm::setAnc, vm::setOff) }
        if (on && e.devices.isNotEmpty()) item { MultipointCard(state) { sheet = true } }
    }
    if (sheet && e.devices.isNotEmpty()) {
        MultipointSheet(state, vm::switchDevice, onManage = { sheet = false; onOpenDevices() }, onDismiss = { sheet = false })
    }
}

@Composable
fun AudioTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues) {
    val e = state.earbuds
    val on = state.connected
    TabColumn(contentPadding) {
        item { AncCard(e, on, vm::setAnc, vm::setOff) }
        item { EqCard(e, on, vm::setEq, vm::setEqCustom) }
        if (e.gestures.isNotEmpty()) item { TouchCard(e, on, 0x01A1 in state.applying, vm::setGesture) }
    }
}

@Composable
fun BatteryTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues) {
    val e = state.earbuds
    TabColumn(contentPadding) {
        item { BatteryCard(e, state.caseReading, state.connected, vm::refreshBattery, showImage = false) }
        item { BatteryStatsCard(state, vm::setBatterySaver) }
        e.batteryProtect?.let { item { ProtectCard(it, state.connected, vm::setBatteryProtect) } }
        item { AgingCard(e.left?.charging == true || e.right?.charging == true) }
    }
}

@Composable
fun MoreTab(
    state: UiState,
    vm: Earbuds,
    contentPadding: PaddingValues,
    onBackgroundChange: (Boolean) -> Unit,
    onNotificationChange: (Boolean) -> Unit,
    onOpenDebug: () -> Unit,
) {
    val e = state.earbuds
    val on = state.connected
    TabColumn(contentPadding) {
        if (e.devices.isNotEmpty() || e.multipoint != null) item { DevicesCard(e, state.deviceMeta, on, state.switching, vm::switchDevice, vm::setMultipoint, vm::setDeviceColor, vm::removeDevice, vm::setDeviceMeta) }
        if (e.wearDetect != null || e.meshUnits != null) item { CareCard(e, on, vm::setWearDetect, vm::resetMesh) }
        item { RulesCard(state, vm::setRules) }
        item { BackgroundCard(state, onBackgroundChange, onNotificationChange) }
        item { ConfigCard(state, vm, onBackgroundChange, onNotificationChange) }
        item {
            SectionCard("Geräteinfo & Diagnose") {
                Text("Firmware: ${e.firmware ?: "unbekannt"}", style = MaterialTheme.typography.bodySmall)
                DiagnosticsButton(state, vm)
                TextButton(onClick = onOpenDebug) { Text("Debug-Konsole öffnen") }
            }
        }
    }
}

/** Short multipoint summary on the overview; the full list lives under Mehr. */
@Composable
private fun MultipointCard(state: UiState, onOpen: () -> Unit) {
    val devices = state.earbuds.devices
    // state: 01 known, 02 connecting, 03 connected, bit 0x04 = active source
    val connected = devices.filter { it.state and 0x03 == 0x03 }
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Multipoint", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("${connected.size}/${devices.size} verbunden", style = MaterialTheme.typography.labelMedium)
            }
            for (d in connected) Text(d.shownName(state.deviceMeta) + if (d.state and 0x04 != 0) " · aktiv" else "", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onOpen) { Text("Geräte anzeigen") }
        }
    }
}

@Composable
private fun ProtectCard(protect: Boolean, enabled: Boolean, onSet: (Boolean) -> Unit) = SectionCard("Optimiertes Laden") {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Earbuds laden im Alltag nur bis 80 % und erst nach sehr leerem Akku wieder voll. Schont den Akku bei häufiger, kurzer Nutzung.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = protect, onCheckedChange = onSet, enabled = enabled)
    }
}

@Composable
private fun BackgroundCard(state: UiState, onBackgroundChange: (Boolean) -> Unit, onNotificationChange: (Boolean) -> Unit) =
    SectionCard("Hintergrund & Benachrichtigung") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Verbunden bleiben, auch wenn die App zu ist (für Kachel, Widget und automatisches Verbinden, " +
                    "wenn die Earbuds aus dem Case kommen). Solange aktiv, kann die Libratone-App nicht verbinden.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = state.background, onCheckedChange = onBackgroundChange)
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
            Text(
                "Akku in der Benachrichtigung anzeigen. Aus: Android verlangt trotzdem eine Benachrichtigung, " +
                    "sie bleibt aber stumm und ohne Symbol in der Statusleiste.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = state.showNotification, onCheckedChange = onNotificationChange, enabled = state.background)
        }
        if (state.background && !state.showNotification) {
            val ctx = LocalContext.current
            // Turning the silent channel off hides the notification; the service keeps running
            TextButton(onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, EarbudsService.CHANNEL_SILENT),
                )
            }) { Text("Benachrichtigung ganz ausblenden …") }
        }
    }
