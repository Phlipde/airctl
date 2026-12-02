package app.airctl.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * One setting: label and switch, below it [status] (the effect of the current setting, e.g. "On – charges to
 * about 80 %") and the [hint], both always visible. No info icon that unfolds text (user: the pop-outs felt
 * fiddly); settings that explain themselves pass no hint (users are mostly power users).
 */
@Composable
internal fun SettingRow(title: String, hint: String?, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true, status: String? = null) =
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
            Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
        }
        if (status != null) Text(
            status,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        if (hint != null) HintText(hint)
    }

/** Label of a block without a switch (e.g. backup, ageing), followed by its [HintText]. */
@Composable
internal fun InfoLabel(title: String, modifier: Modifier = Modifier) =
    Text(title, style = MaterialTheme.typography.bodyLarge, modifier = modifier.padding(top = 12.dp, bottom = 4.dp))

/** Explanation in small text, always shown. */
@Composable
internal fun HintText(hint: String) = Text(
    hint,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(bottom = 8.dp),
)
