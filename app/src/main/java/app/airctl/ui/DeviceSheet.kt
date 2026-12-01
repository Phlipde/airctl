package app.airctl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.DeviceType
import app.airctl.protocol.PairedDevice

/** Device details (PRD SCR-MORE-03 to 06): local alias and type, case LED colour, remove. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DeviceSheet(
    d: PairedDevice,
    meta: DeviceMeta,
    enabled: Boolean,
    onColor: (Int) -> Unit,
    onRemove: () -> Unit,
    onMeta: (DeviceMeta) -> Unit,
    onDismiss: () -> Unit,
) = ModalBottomSheet(onDismissRequest = onDismiss) {
    var alias by remember(d.mac) { mutableStateOf(meta.alias.orEmpty()) }
    var removing by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
        Text(meta.alias ?: d.name, style = MaterialTheme.typography.titleLarge)
        Text("Bluetooth-Name: ${d.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Label("Anzeigename")
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(alias, { alias = it.take(40) }, singleLine = true, placeholder = { Text(d.name) }, modifier = Modifier.weight(1f))
            TextButton(onClick = { onMeta(meta.copy(alias = alias.trim().ifEmpty { null })) }, enabled = alias.trim() != meta.alias.orEmpty()) {
                Text("Speichern")
            }
        }
        Hint("Nur in dieser App. Der Name am Gerät und in Bluetooth bleibt gleich.")

        Label("Gerätetyp")
        FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            for (t in DeviceType.entries) {
                FilterChip(
                    selected = meta.type == t,
                    onClick = { onMeta(meta.copy(type = t.takeIf { meta.type != t })) },
                    label = { Text(t.label) },
                    leadingIcon = { Icon(painterResource(deviceIcon(t)), contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }
        }

        Label("Farbe am Case")
        FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            for ((idx, pair) in ledColors) {
                FilterChip(
                    selected = idx == d.color,
                    onClick = { if (idx != d.color) onColor(idx) },
                    enabled = enabled,
                    label = { Text(pair.first) },
                    leadingIcon = { Box(Modifier.size(14.dp).background(pair.second, CircleShape)) },
                )
            }
        }
        Hint("Die Earbuds speichern je Gerät eine dieser fünf Farben, wie in der Libratone-App. Jede Farbe gibt es nur einmal: Wählst du eine belegte, tauschen die beiden Geräte.")

        // The active source is the phone in use; removing it would cut this very connection
        val active = d.state and 0x04 != 0
        OutlinedButton(onClick = { removing = true }, enabled = enabled && !active, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
            Text(if (active) "Aktives Gerät kann nicht entfernt werden" else "Gerät aus den Earbuds entfernen …")
        }
    }
    if (removing) {
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text("„${meta.alias ?: d.name}“ entfernen?") },
            text = { Text("Die Earbuds vergessen dieses Gerät. Um es wieder zu nutzen, musst du es neu koppeln.") },
            confirmButton = { TextButton(onClick = { removing = false; onRemove() }) { Text("Entfernen") } },
            dismissButton = { TextButton(onClick = { removing = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun Label(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))

@Composable
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
