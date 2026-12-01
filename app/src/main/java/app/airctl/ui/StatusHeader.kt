package app.airctl.ui

import app.airctl.Earbuds
import app.airctl.UiState
import app.airctl.transport.LinkState
import app.airctl.transport.label
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Errors float one layer above the page (elevated card at the top) instead of pushing header and content down.
 */
@Composable
fun ErrorOverlay(state: UiState, vm: Earbuds, modifier: Modifier = Modifier) {
    val msg = state.error ?: return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(msg, color = MaterialTheme.colorScheme.onErrorContainer)
            Row {
                if (state.link is LinkState.Failed) TextButton(onClick = vm::connect) { Text("Erneut versuchen") }
                TextButton(onClick = vm::dismissError) { Text("OK") }
            }
        }
    }
}

/** Permission and connection controls shared by all tabs. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatusHeader(state: UiState, vm: Earbuds, onRequestPermission: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (!state.hasPermission) {
            Text(
                "Die App braucht die Berechtigung „Geräte in der Nähe“, um die gekoppelten Earbuds anzusprechen.",
                modifier = Modifier.padding(top = 12.dp),
            )
            Button(onClick = onRequestPermission, modifier = Modifier.padding(vertical = 8.dp)) { Text("Berechtigung erteilen") }
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(state.selected?.name ?: "Kein Gerät gewählt", style = MaterialTheme.typography.titleMedium)
                if (state.selected != null) Text(
                    when {
                        state.connected && state.applying.isNotEmpty() -> "Wird angewendet …"
                        // Quiet meta line (connected devices) only while connected; firmware lives under Mehr
                        state.connected -> listOfNotNull(
                            state.link.label,
                            state.earbuds.devices.count { it.state and 0x03 == 0x03 }.takeIf { it > 1 }?.let { "$it Geräte" },
                        ).joinToString(" · ")
                        else -> state.link.label
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = when (state.link) {
                        is LinkState.Failed -> MaterialTheme.colorScheme.error
                        LinkState.Connected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Spacer(Modifier.width(8.dp))
            when {
                state.connected -> OutlinedButton(onClick = { vm.disconnect() }) { Text("Trennen") }
                // The status line already says "Verbinde …"; a spinner instead of a second, disabled label
                state.busy -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(40.dp))
                }
                else -> Button(onClick = vm::connect, enabled = state.selected != null) { Text("Verbinden") }
            }
        }
    }
}
