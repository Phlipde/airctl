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

/** Wear detection switch and the microphone-mesh cleaning reminder. */
@Composable
internal fun CareCard(e: EarbudState, enabled: Boolean, onWear: (Boolean) -> Unit, onMeshCleaned: () -> Unit) = SectionCard("Tragen & Pflege") {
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

// Case LED colour per index, values as in the official app's device list
internal val ledColors = linkedMapOf(
    1 to ("Orange" to Color(0xFFFFB74A)), 2 to ("Blau" to Color(0xFF5F5BFF)), 3 to ("Gelb" to Color(0xFFF2FF5C)),
    4 to ("Pink" to Color(0xFFFF96C8)), 5 to ("Türkis" to Color(0xFF3DFBEF)),
)

@Composable
internal fun DevicesCard(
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
