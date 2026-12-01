package app.airctl.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState

/** Active sound preset on the overview: name big, one tap opens the choice (custom EQ stays under Audio). */
@Composable
internal fun PresetRow(e: EarbudState, enabled: Boolean, onSet: (Int) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val current = e.eqPreset?.let { Codes.eqPresets[it] } ?: "–"
    Card(Modifier.fillMaxWidth().clickable(enabled = enabled, onClickLabel = "Klang wählen", role = Role.Button) { open = true }) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("Klang", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("$current  ›", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
    if (open) PresetSheet(e, onDismiss = { open = false }) { onSet(it); open = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetSheet(e: EarbudState, onDismiss: () -> Unit, onSet: (Int) -> Unit) = ModalBottomSheet(onDismissRequest = onDismiss) {
    // Only what these earbuds report; the custom EQ needs its sliders, so it stays on the Audio tab
    val presets = Codes.eqPresets.filterKeys { it != Codes.EQ_CUSTOM && (e.eqPresets.isEmpty() || it in e.eqPresets) }
    Column(Modifier.padding(bottom = 24.dp)) {
        Text("Klang", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        for ((id, label) in presets) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .selectable(selected = e.eqPreset == id, role = Role.RadioButton) { if (e.eqPreset != id) onSet(id) else onDismiss() }
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                RadioButton(selected = e.eqPreset == id, onClick = null)
                Spacer(Modifier.width(12.dp))
                Text(label, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
