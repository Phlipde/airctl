package app.airctl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import app.airctl.R

/**
 * One-line setting with its explanation folded away (DESIGN.md: explanations stay quiet, shown on demand).
 * No [hint] for self-explanatory settings: plain label, no info icon (users are mostly power users).
 * Tapping the label or the info icon unfolds the hint; the switch keeps its own touch target.
 * [status] is the always-visible effect of the current setting (e.g. "On – charges to about 80 %").
 */
@Composable
internal fun SettingRow(title: String, hint: String?, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true, status: String? = null) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            if (hint != null) InfoLabel(title, open, Modifier.weight(1f)) { open = !open }
            else Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
            Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
        }
        if (status != null) Text(
            status,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (hint != null) HintText(hint, open)
    }
}

/** Label with an info icon that toggles a folded hint; used where there is no switch. */
@Composable
internal fun InfoLabel(title: String, open: Boolean, modifier: Modifier = Modifier, onToggle: () -> Unit) =
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clickable(onClickLabel = stringResource(if (open) R.string.setting_hide_hint else R.string.setting_show_hint), onClick = onToggle)
            .padding(vertical = 12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
        Icon(
            painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp).size(16.dp),
        )
    }

@Composable
internal fun HintText(hint: String, open: Boolean) = AnimatedVisibility(open) {
    Text(
        hint,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}
