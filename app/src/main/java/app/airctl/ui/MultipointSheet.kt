package app.airctl.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.airctl.UiState
import app.airctl.protocol.shownName

/** Multipoint quick view (PRD SCR-OV-03): opens half height, drag up to expand; full management stays under Mehr. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MultipointSheet(state: UiState, onConnect: (String) -> Unit, onManage: () -> Unit, onDismiss: () -> Unit) {
    // state: 01 known, 02 connecting, 03 connected, bit 0x04 = active source
    val (connected, other) = state.earbuds.devices.partition { it.state and 0x03 == 0x03 }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 24.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Multipoint", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (connected.size == 1) "1 Gerät verbunden" else "${connected.size} Geräte verbunden",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onDismiss) { Text("Schließen") }
        }
        LazyColumn(Modifier.padding(top = 8.dp)) {
            if (connected.isNotEmpty()) item { SheetHeader("Aktive Verbindungen") }
            items(connected, key = { it.mac }) { d -> SheetRow(d.shownName(state.deviceMeta), if (d.state and 0x04 != 0) "verbunden · aktiv" else "verbunden") }
            if (other.isNotEmpty()) item { SheetHeader("Gekoppelte Geräte") }
            items(other, key = { it.mac }) { d ->
                SheetRow(d.shownName(state.deviceMeta), "gekoppelt · nicht verbunden") {
                    if (state.switching == d.mac || d.state == 0x02) {
                        Text("verbindet …", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    } else {
                        TextButton(onClick = { onConnect(d.mac) }, enabled = state.connected && state.switching == null) { Text("Verbinden") }
                    }
                }
            }
            item {
                HorizontalDivider(Modifier.padding(top = 8.dp))
                TextButton(onClick = onManage, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("Alle Geräte verwalten ›")
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(text: String) = Text(
    text.uppercase(),
    style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
)

@Composable
private fun SheetRow(name: String, status: String, action: @Composable () -> Unit = {}) =
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action()
    }
