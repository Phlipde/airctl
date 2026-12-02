package app.airctl.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.airctl.R
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState

/**
 * Bass/treble of the fixed presets as the official app's sound screen shows them (display only; the earbuds get
 * just the preset number). Custom: the stored levels.
 */
private val PRESET_LEVELS = mapOf(0x00 to (0 to 0), 0x09 to (2 to -1), 0x0A to (-1 to 2))

private val SHORT = mapOf(0x00 to R.string.eq_short_natural, 0x09 to R.string.eq_short_bass, 0x0A to R.string.eq_short_vocal, Codes.EQ_CUSTOM to R.string.eq_short_custom)
private val DESC = mapOf(0x00 to R.string.eq_desc_natural, 0x09 to R.string.eq_desc_bass, 0x0A to R.string.eq_desc_vocal, Codes.EQ_CUSTOM to R.string.eq_desc_custom)

/**
 * Sound on the Audio tab: bass/treble on top, the dial (circle of lines bent by the curve; with the custom EQ two
 * arc sliders beside it, as in the official app), the presets as a connected button group, a one-line description.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EqCard(e: EarbudState, enabled: Boolean, onSet: (Int) -> Unit, onCustom: (Int, Int) -> Unit) = Column(Modifier.fillMaxWidth()) {
    // No card around it (user's wish): the dial is the page's centre piece, a box only made it smaller
    // Custom is always offered (user's wish); earbuds that do not list it may ignore it, the read-back then shows that
    val presets = Codes.eqPresets.filter { e.eqPresets.isEmpty() || it in e.eqPresets || it == Codes.EQ_CUSTOM }
    val preset = e.eqPreset
    val custom = preset == Codes.EQ_CUSTOM
    val (bass, treble) = if (custom) e.eqCustom ?: (0 to 0) else PRESET_LEVELS[preset] ?: (0 to 0)
    // Follows the knobs while dragging; reset whenever the earbuds report other values
    var draft by remember(bass, treble) { mutableStateOf(bass to treble) }

    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
        Level(stringResource(R.string.audio_eq_bass), draft.first)
        Level(stringResource(R.string.audio_eq_treble), draft.second)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SoundDial(
            draft.first, draft.second,
            editable = custom && enabled,
            onChange = { left, v -> draft = if (left) v to draft.second else draft.first to v },
            onDone = { if (draft != bass to treble) onCustom(draft.first, draft.second) },
            modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(0.85f).padding(vertical = 8.dp),
        )
    }
    // Description above the buttons, so the choice and its effect read together
    preset?.let { DESC[it] }?.let {
        Text(
            stringResource(it),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (custom && e.eqPresets.isNotEmpty() && Codes.EQ_CUSTOM !in e.eqPresets) Text(
        stringResource(R.string.eq_custom_unlisted),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    ) {
        presets.forEachIndexed { i, id ->
            ToggleButton(
                checked = preset == id,
                onCheckedChange = { if (preset != id) onSet(id) },
                enabled = enabled,
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                // Four buttons in ~80 dp each: the default 24 dp side padding cut "Natürlich"/"Custom"; same as the ANC group
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) { Text(stringResource(SHORT.getValue(id)), maxLines = 1) }
        }
    }
}

@Composable
private fun Level(label: String, value: Int) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(if (value > 0) "+$value" else "$value", style = MaterialTheme.typography.titleLarge)
}
