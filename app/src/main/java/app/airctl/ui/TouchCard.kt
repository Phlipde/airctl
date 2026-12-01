package app.airctl.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture

/** Touch controls (PRD SCR-AUD-04/05): one section per bud, each row opens a sheet with only the supported actions. */
@Composable
internal fun TouchCard(e: EarbudState, enabled: Boolean, applying: Boolean, onSet: (Gesture) -> Unit) = SectionCard("Touch-Steuerung") {
    var editing by remember { mutableStateOf<Gesture?>(null) }
    for ((side, title) in listOf(1 to "Linker Earbud", 2 to "Rechter Earbud")) {
        val rows = e.gestures.filter { it.side == side }
        if (rows.isEmpty()) continue
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
        for (g in rows) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .clickable(enabled = enabled && !applying, role = Role.Button) { editing = g }
                    .padding(vertical = 12.dp),
            ) {
                Text(tapLabel(g.tap), modifier = Modifier.weight(1f))
                Text(
                    if (applying) "wird angewendet …" else actionLabel(g.action) + "  ›",
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Text(
        "Änderungen gelten erst, wenn die Earbuds sie bestätigt haben.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
    editing?.let { g -> ActionSheet(g, Codes.actionsFor(e.gestureCaps[g.side to g.tap]), onDismiss = { editing = null }) { onSet(it); editing = null } }
}

private fun tapLabel(tap: Int) = if (tap == 2) "Doppeltippen" else "Dreifachtippen"
private fun actionLabel(code: Int) = Codes.gestureActions[code] ?: "Andere (0x%02X)".format(code)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionSheet(g: Gesture, actions: Map<Int, String>, onDismiss: () -> Unit, onApply: (Gesture) -> Unit) =
    ModalBottomSheet(onDismissRequest = onDismiss) {
        var chosen by remember { mutableIntStateOf(g.action) }
        Text(
            "${if (g.side == 1) "Links" else "Rechts"} · Aktion für ${tapLabel(g.tap)}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyColumn(Modifier.padding(top = 8.dp)) {
            items(actions.entries.toList(), key = { it.key }) { (code, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .selectable(selected = chosen == code, role = Role.RadioButton) { chosen = code }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                ) {
                    RadioButton(selected = chosen == code, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Text(label)
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    TextButton(onClick = onDismiss) { Text("Abbrechen") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { onApply(g.copy(action = chosen)) }, enabled = chosen != g.action) { Text("Übernehmen") }
                }
            }
        }
    }
