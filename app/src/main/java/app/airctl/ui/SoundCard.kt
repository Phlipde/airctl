package app.airctl.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.airctl.R
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState

/**
 * Bass/treble of the fixed presets as the official app's sound screen shows them (display only; the earbuds get
 * just the preset number). Custom: the stored levels.
 */
private val PRESET_LEVELS = mapOf(0x00 to (0 to 0), 0x09 to (2 to -1), 0x0A to (-1 to 2))
private val DESC = mapOf(0x00 to R.string.eq_desc_natural, 0x09 to R.string.eq_desc_bass, 0x0A to R.string.eq_desc_vocal, Codes.EQ_CUSTOM to R.string.eq_desc_custom)

private val EarbudState.levels get() = if (eqPreset == Codes.EQ_CUSTOM) eqCustom ?: (0 to 0) else PRESET_LEVELS[eqPreset] ?: (0 to 0)

/** Home: just the presets; bass and treble are on the equalizer page. */
@Composable
internal fun SoundCard(e: EarbudState, enabled: Boolean, onSet: (Int) -> Unit, onEqualizer: () -> Unit) = Card(Modifier.fillMaxWidth(), colors = cardColors()) {
    val res = LocalResources.current
    // Custom is always offered (user's wish); earbuds that do not list it may ignore it, the read-back then shows that
    val presets = Codes.eqPresets.filter { e.eqPresets.isEmpty() || it in e.eqPresets || it == Codes.EQ_CUSTOM }
    // The button is 48 dp high: less padding around it puts the title where the other cards have theirs
    Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.audio_eq_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
        TextButton(onClick = onEqualizer) {
            Text(stringResource(R.string.home_equalizer))
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
        Text(
            DESC[e.eqPreset]?.let { stringResource(it) }.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        ChoiceRow(presets, e.eqPreset, enabled, onSet) { res.eqName(it) }
    }
}

/** Bass and treble by hand on the wave dial (no card around it: user's wish); moving a knob switches to the custom sound. */
@Composable
internal fun EqualizerDial(e: EarbudState, enabled: Boolean, onCustom: (Int, Int) -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    val levels = e.levels
    var draft by remember(levels) { mutableStateOf(levels) }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        Level(stringResource(R.string.audio_eq_bass), draft.first)
        Level(stringResource(R.string.audio_eq_treble), draft.second)
    }
    SoundDial(
        draft.first, draft.second,
        editable = enabled,
        onChange = { left, v -> draft = if (left) v to draft.second else draft.first to v },
        onDone = { if (draft != levels) onCustom(draft.first, draft.second) },
        modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(0.85f).padding(vertical = 16.dp),
    )
    Column(Modifier.fillMaxWidth()) {
        if (e.eqPreset != Codes.EQ_CUSTOM) HintText(stringResource(R.string.home_eq_switches))
        if (e.eqPresets.isNotEmpty() && Codes.EQ_CUSTOM !in e.eqPresets) HintText(stringResource(R.string.eq_custom_unlisted))
    }
}

@Composable
private fun Level(label: String, value: Int) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(signed(value), style = MaterialTheme.typography.headlineSmall)
}

private fun signed(v: Int) = if (v > 0) "+$v" else if (v < 0) "−${-v}" else "0"
