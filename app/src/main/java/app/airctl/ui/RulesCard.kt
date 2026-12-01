package app.airctl.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.airctl.UiState
import app.airctl.protocol.AutoRule
import app.airctl.protocol.Codes
import app.airctl.protocol.RuleAction
import app.airctl.protocol.Trigger

/** Automatic profiles (PRD Phase 4): each rule shows its trigger; the last run is shown, nothing happens unseen. */
@Composable
internal fun RulesCard(state: UiState, onRules: (List<AutoRule>) -> Unit) = SectionCard("Automatisch") {
    var adding by remember { mutableStateOf(false) }
    if (state.rules.isEmpty()) {
        Text(
            "Keine Regeln. Beispiel: „Beim Verbinden → Transparenz“ oder „Akku ≤ 20 % → 0 %“ (spart Strom).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    for ((i, r) in state.rules.withIndex()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.label, modifier = Modifier.weight(1f))
            TextButton(onClick = { onRules(state.rules.filterIndexed { j, _ -> j != i }) }) { Text("Entfernen") }
        }
    }
    state.lastRule?.let { Text("Zuletzt: $it", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
    TextButton(onClick = { adding = true }) { Text("Regel hinzufügen …") }
    if (adding) AddRuleDialog(state, onDismiss = { adding = false }) { onRules(state.rules + it); adding = false }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRuleDialog(state: UiState, onDismiss: () -> Unit, onAdd: (AutoRule) -> Unit) {
    val triggers = listOf(Trigger.OnConnect, Trigger.BatteryAtMost(30), Trigger.BatteryAtMost(20), Trigger.BatteryAtMost(10))
    val e = state.earbuds
    val actions: List<RuleAction> = listOf(RuleAction.SetAnc(Codes.ANC_ON, 0)) +
        Codes.ancModes.keys.map { RuleAction.SetAnc(it, 100) } +
        // The custom EQ is unreliable on these earbuds and needs its levels: not offered here
        Codes.eqPresets.keys.filter { it != Codes.EQ_CUSTOM && (e.eqPresets.isEmpty() || it in e.eqPresets) }.map { RuleAction.SetEq(it) }
    var trigger by remember { mutableStateOf<Trigger>(Trigger.OnConnect) }
    var action by remember { mutableStateOf(actions[1]) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Regel hinzufügen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Wann", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (t in triggers) FilterChip(trigger == t, { trigger = t }, label = { Text(AutoRule(t, action).label.substringBefore(" →")) })
                }
                Text("Dann", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (a in actions) FilterChip(action == a, { action = a }, label = { Text(AutoRule(trigger, a).label.substringAfter("→ ")) })
                }
                Text(
                    if (trigger is Trigger.BatteryAtMost) "Läuft einmal je Entladung, wenn der leerere Earbud den Wert erreicht."
                    else "Läuft bei jeder neuen Verbindung, sobald Modus und Klang gelesen sind.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(AutoRule(trigger, action)) }) { Text("Hinzufügen") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}
