package app.airctl.ui

import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ToggleButton
import androidx.compose.ui.semantics.role
import app.airctl.Earbuds
import app.airctl.UiState
import android.content.Intent
import android.provider.Settings
import app.airctl.EarbudsService
import app.airctl.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.clickable
import app.airctl.protocol.PairedDevice
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.airctl.protocol.Battery
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture
import app.airctl.protocol.heroImage
import app.airctl.vendorImage
import app.airctl.protocol.color
import app.airctl.protocol.meshHours
import app.airctl.protocol.MESH_REMIND_HOURS
import kotlin.math.roundToInt

@Composable
internal fun AncCard(e: EarbudState, enabled: Boolean, onSet: (Int, Int) -> Unit, plain: Boolean = false) =
    if (plain) Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) { AncControls(e, enabled, onSet) }
    // The mode buttons explain themselves; only the card among other cards (Audio tab) keeps a heading
    else SectionCard(stringResource(R.string.audio_anc_title)) { AncControls(e, enabled, onSet) }

/**
 * Four modes in one row. The ANC button shows the strength and opens [AncSheet] (on choosing ANC and on a second tap),
 * so no fixed slider area sits below. Min (strength 0) is the stand-in for the missing off mode.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AncControls(e: EarbudState, enabled: Boolean, onSet: (Int, Int) -> Unit) {
    val res = LocalResources.current
    val modes = Codes.ancModes.map { it to if (it == Codes.ANC_ON) stringResource(R.string.audio_anc_short) else res.ancMode(it) }
    val anc = e.anc
    val ancOn = anc?.mode == Codes.ANC_ON
    var sheet by remember { mutableStateOf(false) }
    // Expressive connected button group: the chosen mode rounds out and the pressed one springs (MotionScheme.expressive)
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween), modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { i, (code, label) ->
            ToggleButton(
                checked = anc?.mode == code,
                onCheckedChange = { if (code == Codes.ANC_ON) { if (!ancOn) onSet(code, 100); sheet = true } else onSet(code, 100) },
                enabled = enabled,
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.weight(if (code == Codes.ANC_TRANSPARENT || (code == Codes.ANC_ON && ancOn)) 1.5f else 1f)
                    .semantics { role = Role.RadioButton },
            ) {
                // Shrink the text instead of clipping "Transparenz"
                BasicText(
                    if (code == Codes.ANC_ON && ancOn) stringResource(R.string.audio_anc_level, res.ancLevel(anc.level)) else label,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(color = LocalContentColor.current),
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = MaterialTheme.typography.labelMedium.fontSize),
                )
            }
        }
    }
    if (sheet && ancOn && enabled) AncSheet(anc.level, onSet = { onSet(Codes.ANC_ON, it) }, onDismiss = { sheet = false })
}

@Composable
internal fun EqCard(e: EarbudState, enabled: Boolean, onSet: (Int) -> Unit, onCustom: (Int, Int) -> Unit) = SectionCard(stringResource(R.string.audio_eq_title)) {
    val res = LocalResources.current
    // Until the earbuds list their presets, leave out the custom EQ (most don't offer it), so it does not flash and vanish
    val presets = Codes.eqPresets.filter { if (e.eqPresets.isEmpty()) it != Codes.EQ_CUSTOM else it in e.eqPresets }
    for (id in presets) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .selectable(selected = e.eqPreset == id, enabled = enabled, role = Role.RadioButton) { onSet(id) }
                .padding(vertical = 4.dp),
        ) {
            RadioButton(selected = e.eqPreset == id, onClick = null, enabled = enabled)
            Spacer(Modifier.width(8.dp))
            Text(res.eqName(id))
        }
    }
    if (e.eqPreset == Codes.EQ_CUSTOM) {
        val (bass, treble) = e.eqCustom ?: (0 to 0)
        LevelSlider(stringResource(R.string.audio_eq_bass), bass, enabled) { onCustom(it, treble) }
        LevelSlider(stringResource(R.string.audio_eq_treble), treble, enabled) { onCustom(bass, it) }
    }
}

/** One custom EQ band, 7 steps from -3 to +3; sends once on release. */
@Composable
internal fun LevelSlider(label: String, value: Int, enabled: Boolean, onSet: (Int) -> Unit) {
    val slider = remember(value) { SliderState(value.toFloat(), steps = 5, trackRange = -3f..3f) }
    val shown = slider.value.roundToInt()
    Text(
        "$label ${if (shown > 0) "+$shown" else "$shown"}",
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(top = 8.dp),
    )
    Slider(
        state = slider,
        onValueChange = { slider.value = it },
        onValueChangeFinished = { slider.value.roundToInt().let { if (it != value) onSet(it) } },
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = label },
    )
}
