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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import app.airctl.R
import app.airctl.UiState
import app.airctl.protocol.AutoRule
import app.airctl.protocol.Codes
import app.airctl.protocol.RuleAction
import app.airctl.protocol.Trigger

/** Automatic profiles (PRD Phase 4): each rule shows its trigger; the last run is shown, nothing happens unseen. */
@Composable
internal fun RulesCard(state: UiState, onRules: (List<AutoRule>) -> Unit) = SectionCard(stringResource(R.string.rules_title)) {
    var adding by remember { mutableStateOf(false) }
    val res = LocalResources.current
    if (state.rules.isEmpty()) {
        Text(
            stringResource(R.string.rules_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    for ((i, r) in state.rules.withIndex()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(res.ruleLabel(r.trigger, r.action), modifier = Modifier.weight(1f))
            TextButton(onClick = { onRules(state.rules.filterIndexed { j, _ -> j != i }) }) { Text(stringResource(R.string.rules_remove)) }
        }
    }
    state.lastRule?.let { Text(stringResource(R.string.rules_last, it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
    TextButton(onClick = { adding = true }) { Text(stringResource(R.string.rules_add_button)) }
    if (adding) AddRuleDialog(state, onDismiss = { adding = false }) { onRules(state.rules + it); adding = false }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRuleDialog(state: UiState, onDismiss: () -> Unit, onAdd: (AutoRule) -> Unit) {
    val triggers = listOf(Trigger.OnConnect, Trigger.BatteryAtMost(30), Trigger.BatteryAtMost(20), Trigger.BatteryAtMost(10))
    val e = state.earbuds
    val res = LocalResources.current
    val actions: List<RuleAction> = listOf(RuleAction.SetAnc(Codes.ANC_ON, 0)) +
        Codes.ancModes.map { RuleAction.SetAnc(it, 100) } +
        // The custom EQ is unreliable on these earbuds and needs its levels: not offered here
        Codes.eqPresets.filter { it != Codes.EQ_CUSTOM && (e.eqPresets.isEmpty() || it in e.eqPresets) }.map { RuleAction.SetEq(it) }
    var trigger by remember { mutableStateOf<Trigger>(Trigger.OnConnect) }
    var action by remember { mutableStateOf(actions[1]) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rules_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.rules_when), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (t in triggers) FilterChip(trigger == t, { trigger = t }, label = { Text(res.ruleTrigger(t)) })
                }
                Text(stringResource(R.string.rules_then), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                for (group in actions.partition { it is RuleAction.SetAnc }.toList()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (a in group) FilterChip(action == a, { action = a }, label = { Text(res.ruleAction(a)) })
                }
                Text(
                    stringResource(if (trigger is Trigger.BatteryAtMost) R.string.rules_hint_battery else R.string.rules_hint_connect),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(AutoRule(trigger, action)) }) { Text(stringResource(R.string.rules_add)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.rules_cancel)) } },
    )
}
