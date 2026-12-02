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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.airctl.R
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
                Text(stringResource(R.string.multipoint_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    pluralStringResource(R.plurals.multipoint_connected, connected.size, connected.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.multipoint_close)) }
        }
        LazyColumn(Modifier.padding(top = 8.dp)) {
            if (connected.isNotEmpty()) item { SheetHeader(stringResource(R.string.multipoint_active_connections)) }
            items(connected, key = { it.mac }) { d -> SheetRow(d.shownName(state.deviceMeta), stringResource(if (d.state and 0x04 != 0) R.string.device_ui_status_active else R.string.device_ui_status_connected)) }
            if (other.isNotEmpty()) item { SheetHeader(stringResource(R.string.multipoint_paired_devices)) }
            items(other, key = { it.mac }) { d ->
                SheetRow(d.shownName(state.deviceMeta), stringResource(R.string.device_ui_status_paired)) {
                    if (state.switching == d.mac || d.state == 0x02) {
                        Text(stringResource(R.string.device_ui_status_connecting), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    } else {
                        TextButton(onClick = { onConnect(d.mac) }, enabled = state.connected && state.switching == null) { Text(stringResource(R.string.device_ui_connect)) }
                    }
                }
            }
            item {
                HorizontalDivider(Modifier.padding(top = 8.dp))
                TextButton(onClick = onManage, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.multipoint_manage))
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
