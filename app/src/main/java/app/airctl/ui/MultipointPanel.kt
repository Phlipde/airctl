package app.airctl.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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

/**
 * Multipoint on the overview (PRD SCR-OV-03), shown in full on the page instead of a sheet: connected and paired
 * devices, switching, and the way to the management under Mehr.
 */
@Composable
internal fun MultipointPanel(state: UiState, onConnect: (String) -> Unit, onManage: () -> Unit) = Card(Modifier.fillMaxWidth()) {
    // state: 01 known, 02 connecting, 03 connected, bit 0x04 = active source
    val (connected, other) = state.earbuds.devices.partition { it.state and 0x03 == 0x03 }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        Text(stringResource(R.string.multipoint_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(
            pluralStringResource(R.plurals.multipoint_connected, connected.size, connected.size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    for (d in connected) SheetRow(d.shownName(state.deviceMeta), stringResource(if (d.state and 0x04 != 0) R.string.device_ui_status_active else R.string.device_ui_status_connected))
    for (d in other) SheetRow(d.shownName(state.deviceMeta), stringResource(R.string.device_ui_status_paired)) {
        if (state.switching == d.mac || d.state == 0x02) {
            Text(stringResource(R.string.device_ui_status_connecting), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        } else {
            TextButton(onClick = { onConnect(d.mac) }, enabled = state.connected && state.switching == null) { Text(stringResource(R.string.device_ui_connect)) }
        }
    }
    TextButton(onClick = onManage, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) { Text(stringResource(R.string.multipoint_manage)) }
}

@Composable
private fun SheetRow(name: String, status: String, action: @Composable () -> Unit = {}) =
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action()
    }
