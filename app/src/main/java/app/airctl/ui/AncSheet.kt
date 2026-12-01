package app.airctl.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Text on the ANC button: the ends by name, values between as percent. */
internal fun ancLevelText(level: Int) = when (level) {
    0 -> "Min"
    100 -> "Max"
    else -> "$level %"
}

/**
 * ANC strength in a bottom sheet like the multipoint one: Min / Max as quick choices, the slider for values between.
 * Level 0 (Min) is the stand-in for the missing off mode. The slider sends once on release.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AncSheet(level: Int, onSet: (Int) -> Unit, onDismiss: () -> Unit) = ModalBottomSheet(onDismissRequest = onDismiss) {
    var v by remember(level) { mutableFloatStateOf(level.toFloat()) }
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Geräuschreduzierung", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Stärke ${ancLevelText(v.roundToInt())}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onDismiss) { Text("Schließen") }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        ) {
            for ((value, label) in listOf(0 to "Min", 100 to "Max")) {
                ToggleButton(
                    checked = level == value,
                    onCheckedChange = { if (level != value) onSet(value) },
                    shapes = if (value == 0) ButtonGroupDefaults.connectedLeadingButtonShapes() else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                ) { Text(label) }
            }
        }
        Slider(
            value = v,
            onValueChange = { v = it },
            onValueChangeFinished = { if (v.roundToInt() != level) onSet(v.roundToInt()) },
            valueRange = 0f..100f,
            modifier = Modifier.padding(top = 16.dp).semantics { contentDescription = "ANC-Stärke" },
        )
    }
}
