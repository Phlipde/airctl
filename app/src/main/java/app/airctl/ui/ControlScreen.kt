package app.airctl.ui

import app.airctl.Earbuds
import app.airctl.UiState
import android.content.Intent
import android.provider.Settings
import app.airctl.EarbudsService
import app.airctl.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.clickable
import app.airctl.protocol.PairedDevice
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.airctl.protocol.Battery
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture
import app.airctl.protocol.heroImage
import app.airctl.vendorImage
import app.airctl.protocol.color
import app.airctl.protocol.meshHours
import app.airctl.protocol.MESH_REMIND_HOURS
import kotlin.math.roundToInt

@Composable
fun ControlScreen(
    state: UiState,
    vm: Earbuds,
    contentPadding: PaddingValues,
    onBackgroundChange: (Boolean) -> Unit,
    onNotificationChange: (Boolean) -> Unit,
) {
    val e = state.earbuds
    val on = state.connected
    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(horizontal = 16.dp),
    ) {
        item { BatteryCard(e, on, vm::refreshBattery) }
        item { BatteryStatsCard(state, vm::setBatterySaver) }
        item { AncCard(e, on, vm::setAnc, vm::setOff) }
        item { EqCard(e, on, vm::setEq, vm::setEqCustom) }
        if (e.gestures.isNotEmpty()) item { GestureCard(e, on, vm::setGesture) }
        e.batteryProtect?.let { protect ->
            item {
                SectionCard("Optimiertes Laden") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Earbuds laden im Alltag nur bis 80 % und erst nach sehr leerem Akku wieder voll. Schont den Akku bei häufiger, kurzer Nutzung.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = protect, onCheckedChange = vm::setBatteryProtect, enabled = on)
                    }
                }
            }
        }
        if (e.wearDetect != null || e.meshUnits != null) item { CareCard(e, on, vm::setWearDetect, vm::resetMesh) }
        if (e.devices.isNotEmpty() || e.multipoint != null) item { DevicesCard(e, on, state.switching, vm::switchDevice, vm::setMultipoint, vm::setDeviceColor, vm::removeDevice) }
        item {
            SectionCard("Hintergrund") {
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
        }
        e.firmware?.let { item { Text("Firmware: $it", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 16.dp)) } }
    }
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
private fun BatteryCard(e: EarbudState, enabled: Boolean, onRefresh: () -> Unit) = SectionCard("Akku") {
    // One picture of the whole set that follows the wear state (bud in case, out, missing, lid closed)
    val hero = vendorImage(e.heroImage(enabled), e.color)
    if (hero != 0) {
        Image(
            painterResource(hero),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(160.dp).padding(bottom = 8.dp),
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BatteryValue("Links", e.left, Modifier.weight(1f), e.leftStatus?.label)
        BatteryValue("Rechts", e.right, Modifier.weight(1f), e.rightStatus?.label)
        BatteryValue("Case", e.case, Modifier.weight(1f), null)
    }
    TextButton(onClick = onRefresh, enabled = enabled) { Text("Aktualisieren") }
}

/** Wear detection switch and the microphone-mesh cleaning reminder. */
@Composable
private fun CareCard(e: EarbudState, enabled: Boolean, onWear: (Boolean) -> Unit, onMeshCleaned: () -> Unit) = SectionCard("Tragen & Pflege") {
    e.wearDetect?.let { wear ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Trageerkennung: Musik pausiert, wenn du einen Earbud herausnimmst, und läuft beim Einsetzen weiter.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = wear, onCheckedChange = onWear, enabled = enabled)
        }
    }
    e.meshHours?.let { hours ->
        var confirm by remember { mutableStateOf(false) }
        val due = hours >= MESH_REMIND_HOURS
        Text(
            "Mikrofongitter: ca. $hours h genutzt seit der letzten Reinigung" +
                if (due) ". Zeit zum Reinigen: Gitter vorsichtig mit einer weichen, trockenen Bürste säubern." else
                    " (Erinnerung ab $MESH_REMIND_HOURS h).",
            style = MaterialTheme.typography.bodySmall,
            color = if (due) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = if (e.wearDetect != null) 12.dp else 0.dp),
        )
        TextButton(onClick = { confirm = true }, enabled = enabled && hours > 0) { Text("Gereinigt – Zähler zurücksetzen") }
        if (confirm) {
            AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text("Zähler zurücksetzen?") },
                text = { Text("Nur bestätigen, wenn du das Mikrofongitter gerade gereinigt hast.") },
                confirmButton = { TextButton(onClick = { onMeshCleaned(); confirm = false }) { Text("Zurücksetzen") } },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("Abbrechen") } },
            )
        }
    }
}

/** Resource id of an optional manufacturer image in the earbuds' colour (0 if this build has none). */
@Composable
private fun vendorImage(name: String, color: String?): Int {
    val ctx = LocalContext.current
    return remember(name, color) { if (color != null) vendorImage(ctx, name, color) else vendorImage(ctx, name) }
}

@Composable
private fun BatteryValue(label: String, b: Battery?, modifier: Modifier, where: String?) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(b?.let { "${it.percent} %" } ?: "–", style = MaterialTheme.typography.headlineSmall)
        val info = listOfNotNull(where, "lädt".takeIf { b?.charging == true }).joinToString(" · ")
        if (info.isNotEmpty()) Text(info, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun AncCard(e: EarbudState, enabled: Boolean, onSet: (Int, Int) -> Unit, onOff: (Boolean) -> Unit) =
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { AncControls(e, enabled, onSet, onOff) } }

/** Title with the power toggle ("Aus"), the four modes below, strength slider while ANC is on. */
@Composable
internal fun AncControls(e: EarbudState, enabled: Boolean, onSet: (Int, Int) -> Unit, onOff: (Boolean) -> Unit) {
    val modes = Codes.ancModes.entries.toList()
    val anc = e.anc
    val off = anc?.off == true
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Klangmodus", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        FilledIconToggleButton(checked = off, onCheckedChange = onOff, enabled = enabled) {
            Icon(painterResource(R.drawable.ic_power), contentDescription = "Aus", modifier = Modifier.size(20.dp))
        }
    }
    Row(Modifier.padding(top = 8.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            modes.forEachIndexed { i, (code, label) ->
                SegmentedButton(
                    selected = !off && anc?.mode == code,
                    onClick = { onSet(code, if (code == Codes.ANC_ON) anc?.level?.takeIf { anc.mode == code && !off } ?: 100 else 100) },
                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                    enabled = enabled,
                    modifier = Modifier.weight(if (code == Codes.ANC_TRANSPARENT) 1.6f else 1f),
                    icon = {}, // no check mark: "Transparenz" must fit on one line
                ) {
                    // Four segments: shrink the text instead of clipping "Transparenz"
                    BasicText(
                        if (code == Codes.ANC_ON) "ANC" else label,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium.copy(color = LocalContentColor.current),
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.labelMedium.fontSize),
                    )
                }
            }
        }
    }
    if (off) {
        Text(
            "Aus: Geräuschreduzierung auf 0 %. Einen echten Aus-Modus haben die AIR+ 3 nicht.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    } else if (anc?.mode == Codes.ANC_ON) {
        // Local value while dragging; the command goes out once on release. 0 % is "Aus", so the slider starts at 1.
        var level by remember(anc.level) { mutableFloatStateOf(anc.level.toFloat()) }
        Text("Stärke ${level.toInt()} %", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 12.dp))
        Slider(
            value = level,
            onValueChange = { level = it },
            onValueChangeFinished = { onSet(Codes.ANC_ON, level.toInt()) },
            valueRange = 1f..100f,
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = "ANC-Stärke" },
        )
    }
}

@Composable
private fun EqCard(e: EarbudState, enabled: Boolean, onSet: (Int) -> Unit, onCustom: (Int, Int) -> Unit) = SectionCard("Klang") {
    val presets = Codes.eqPresets.filterKeys { e.eqPresets.isEmpty() || it in e.eqPresets }
    for ((id, label) in presets) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .selectable(selected = e.eqPreset == id, enabled = enabled, role = Role.RadioButton) { onSet(id) }
                .padding(vertical = 4.dp),
        ) {
            RadioButton(selected = e.eqPreset == id, onClick = null, enabled = enabled)
            Spacer(Modifier.width(8.dp))
            Text(label)
        }
    }
    if (e.eqPreset == Codes.EQ_CUSTOM) {
        val (bass, treble) = e.eqCustom ?: (0 to 0)
        LevelSlider("Bass", bass, enabled) { onCustom(it, treble) }
        LevelSlider("Höhen", treble, enabled) { onCustom(bass, it) }
    }
}

/** One custom EQ band, 7 steps from -3 to +3; sends once on release. */
@Composable
private fun LevelSlider(label: String, value: Int, enabled: Boolean, onSet: (Int) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val shown = v.roundToInt()
    Text(
        "$label ${if (shown > 0) "+$shown" else "$shown"}",
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(top = 8.dp),
    )
    Slider(
        value = v,
        onValueChange = { v = it },
        onValueChangeFinished = { if (v.roundToInt() != value) onSet(v.roundToInt()) },
        valueRange = -3f..3f,
        steps = 5,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = label },
    )
}

@Composable
private fun GestureCard(e: EarbudState, enabled: Boolean, onSet: (Gesture) -> Unit) = SectionCard("Tippen") {
    for (g in e.gestures) {
        var open by remember { mutableStateOf(false) }
        val current = Codes.gestureActions[g.action] ?: "Andere (0x%02X)".format(g.action)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${if (g.side == 1) "Links" else "Rechts"} · ${if (g.tap == 2) "2×" else "3×"} tippen",
                modifier = Modifier.weight(1f),
            )
            Box {
                TextButton(onClick = { open = true }, enabled = enabled) { Text(current) }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    for ((code, label) in Codes.actionsFor(e.gestureCaps[g.side to g.tap])) {
                        DropdownMenuItem(text = { Text(label) }, onClick = { open = false; onSet(g.copy(action = code)) })
                    }
                }
            }
        }
    }
}

// Case LED colour per index, values as in the official app's device list
private val ledColors = linkedMapOf(
    1 to ("Orange" to Color(0xFFFFB74A)), 2 to ("Blau" to Color(0xFF5F5BFF)), 3 to ("Gelb" to Color(0xFFF2FF5C)),
    4 to ("Pink" to Color(0xFFFF96C8)), 5 to ("Türkis" to Color(0xFF3DFBEF)),
)

@Composable
private fun DevicesCard(
    e: EarbudState,
    enabled: Boolean,
    switching: String?,
    onConnect: (String) -> Unit,
    onMultipoint: (Boolean) -> Unit,
    onColor: (String, Int) -> Unit,
    onRemove: (String) -> Unit,
) = SectionCard("Geräte") {
    var removing by remember { mutableStateOf<PairedDevice?>(null) }
    removing?.let { d ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("„${d.name}“ entfernen?") },
            text = { Text("Die Earbuds vergessen dieses Gerät. Um es wieder zu nutzen, musst du es neu koppeln.") },
            confirmButton = { TextButton(onClick = { onRemove(d.mac); removing = null }) { Text("Entfernen") } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Abbrechen") } },
        )
    }
    e.multipoint?.let { multi ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
            Text(
                "Mehrere Geräte gleichzeitig (Multipoint). Aus: nur ein Gerät bleibt verbunden.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = multi, onCheckedChange = onMultipoint, enabled = enabled)
        }
    }
    if (e.devices.isNotEmpty()) {
        Text(
            "Gerät antippen: Farbe am Case ändern oder entfernen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    for (d in e.devices) {
        var menu by remember { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).clickable(enabled = enabled) { menu = true }.padding(vertical = 8.dp),
            ) {
                Box(Modifier.size(12.dp).background(ledColors[d.color]?.second ?: Color.Gray, CircleShape))
                Spacer(Modifier.width(12.dp))
                Text(d.name)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Text("Farbe am Case", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    for ((idx, pair) in ledColors) {
                        DropdownMenuItem(
                            text = { Text(pair.first + if (idx == d.color) "  ✓︎" else "") },
                            leadingIcon = { Box(Modifier.size(14.dp).background(pair.second, CircleShape)) },
                            onClick = { menu = false; if (idx != d.color) onColor(d.mac, idx) },
                        )
                    }
                    HorizontalDivider()
                    // The active source is the phone in use; removing it would cut this very connection
                    val active = d.state and 0x04 != 0
                    DropdownMenuItem(
                        text = { Text(if (active) "Entfernen (aktives Gerät nicht möglich)" else "Entfernen …") },
                        enabled = !active,
                        onClick = { menu = false; removing = d },
                    )
                }
            }
            // state: 01 known, 02 connecting, 03 connected, bit 0x04 = active audio source (07)
            if (switching == d.mac || d.state == 0x02) {
                Text("verbindet …", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            } else if (d.state and 0x03 != 0x03) {
                // Same action as "Verbinden" in the official app's device switcher (0x0345)
                TextButton(onClick = { onConnect(d.mac) }, enabled = enabled && switching == null) { Text("Verbinden") }
            } else {
                Text(
                    if (d.state and 0x04 != 0) "aktiv" else "verbunden",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
