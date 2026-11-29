package app.airctl.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.airctl.protocol.Command
import app.airctl.protocol.Commands

@Composable
fun ConsoleScreen(
    state: UiState,
    vm: ConsoleViewModel,
    contentPadding: PaddingValues,
    onRequestPermission: () -> Unit,
    onShareLog: () -> Unit,
) {
    var showDevices by rememberSaveable { mutableStateOf(false) }
    var raw by rememberSaveable { mutableStateOf("") }

    LazyColumn(contentPadding = contentPadding, modifier = Modifier.padding(horizontal = 16.dp)) {
        item { Text("AIR+ Control · Debug", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 12.dp)) }

        state.error?.let { msg ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(msg, color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = vm::dismissError) { Text("OK") }
                    }
                }
            }
        }

        if (!state.hasPermission) {
            item {
                Text("Die App braucht die Berechtigung „Geräte in der Nähe“, um die gekoppelten Earbuds anzusprechen.")
                Button(onClick = onRequestPermission, modifier = Modifier.padding(top = 8.dp)) { Text("Berechtigung erteilen") }
            }
            return@LazyColumn
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.selected?.name ?: "Kein Gerät gewählt", fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                TextButton(onClick = { showDevices = !showDevices }, enabled = !state.connected) {
                    Text(if (showDevices) "Fertig" else "Gerät ändern")
                }
            }
        }
        if (showDevices && !state.connected) {
            items(state.devices, key = { it.address }) { d ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { vm.select(d); showDevices = false },
                ) {
                    RadioButton(selected = d == state.selected, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    Text(d.name)
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                if (state.connected) {
                    OutlinedButton(onClick = { vm.disconnect() }) { Text("Trennen") }
                } else {
                    Button(onClick = vm::connect, enabled = state.selected != null && !state.busy) {
                        Text(if (state.busy) "Verbinde …" else "Verbinden")
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(if (state.connected) "verbunden" else "getrennt", style = MaterialTheme.typography.bodyMedium)
            }
        }

        item { Section("Lesen") }
        item { CommandButtons(Commands.read, enabled = state.connected, onClick = vm::send) }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                Text("Schreibbefehle erlauben", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Switch(checked = state.writesEnabled, onCheckedChange = vm::setWritesEnabled)
            }
        }
        item { CommandButtons(Commands.write, enabled = state.connected && state.writesEnabled, onClick = vm::send) }

        item { Section("Roh senden") }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    label = { Text("Befehl + Payload (hex), z. B. 0303") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { vm.sendRaw(raw) }, enabled = state.connected && raw.isNotBlank()) { Text("Senden") }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
                Text("Log", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onShareLog, enabled = state.log.isNotEmpty()) { Text("Teilen") }
                TextButton(onClick = vm::clearLog, enabled = state.log.isNotEmpty()) { Text("Leeren") }
            }
        }
        items(state.log.asReversed()) { e ->
            Column(Modifier.padding(vertical = 4.dp)) {
                Text("${e.time} ${if (e.outgoing) "→" else "←"} ${e.text}", style = MaterialTheme.typography.bodySmall)
                if (e.hex.isNotEmpty()) {
                    Text(e.hex, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun Section(title: String) =
    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))

@Composable
private fun CommandButtons(commands: List<Command>, enabled: Boolean, onClick: (Command) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (c in commands) OutlinedButton(onClick = { onClick(c) }, enabled = enabled) { Text(c.label) }
    }
}
