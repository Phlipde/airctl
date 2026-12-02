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
import android.content.res.Resources
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.airctl.R
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture

/** Touch controls (PRD SCR-AUD-04/05): one section per bud, each row opens a sheet with only the supported actions. */
@Composable
internal fun TouchCard(e: EarbudState, enabled: Boolean, applying: Boolean, onSet: (Gesture) -> Unit) = SectionCard(stringResource(R.string.audio_touch_title)) {
    val res = LocalResources.current
    var editing by remember { mutableStateOf<Gesture?>(null) }
    for ((side, title) in listOf(1 to stringResource(R.string.audio_touch_left), 2 to stringResource(R.string.audio_touch_right))) {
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
                Text(tapLabel(res, g.tap), modifier = Modifier.weight(1f))
                Text(
                    if (applying) stringResource(R.string.audio_touch_applying) else res.actionName(g.action) + "  ›",
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Text(
        stringResource(R.string.audio_touch_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
    editing?.let { g -> ActionSheet(g, Codes.actionsFor(e.gestureCaps[g.side to g.tap]), onDismiss = { editing = null }) { onSet(it); editing = null } }
}

private fun tapLabel(res: Resources, tap: Int) = res.getString(if (tap == 2) R.string.audio_tap_double else R.string.audio_tap_triple)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionSheet(g: Gesture, actions: List<Int>, onDismiss: () -> Unit, onApply: (Gesture) -> Unit) =
    ModalBottomSheet(onDismissRequest = onDismiss) {
        val res = LocalResources.current
        var chosen by remember { mutableIntStateOf(g.action) }
        Text(
            stringResource(R.string.audio_touch_sheet_title, res.side(if (g.side == 1) "L" else "R"), tapLabel(res, g.tap)),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyColumn(Modifier.padding(top = 8.dp)) {
            items(actions, key = { it }) { code ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .selectable(selected = chosen == code, role = Role.RadioButton) { chosen = code }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                ) {
                    RadioButton(selected = chosen == code, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Text(res.actionName(code))
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.audio_cancel)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { onApply(g.copy(action = chosen)) }, enabled = chosen != g.action) { Text(stringResource(R.string.audio_apply)) }
                }
            }
        }
    }
