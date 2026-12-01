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
internal fun AncCard(e: EarbudState, enabled: Boolean, onSet: (Int, Int) -> Unit, onOff: (Boolean) -> Unit) =
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { AncControls(e, enabled, onSet, onOff) } }

/** Five modes in one row ("0 %" = ANC at strength 0, the earbuds have no off mode); strength slider below in a fixed-height area. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AncControls(e: EarbudState, enabled: Boolean, onSet: (Int, Int) -> Unit, onOff: (Boolean) -> Unit) {
    val modes = listOf(ZERO to "0 %") + Codes.ancModes.entries.map { it.key to if (it.key == Codes.ANC_ON) "ANC" else it.value }
    val anc = e.anc
    val off = anc?.off == true
    Text("Geräuschsteuerung", style = MaterialTheme.typography.titleMedium)
    // Expressive connected button group: the chosen mode rounds out and the pressed one springs (MotionScheme.expressive)
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        modes.forEachIndexed { i, (code, label) ->
            val checked = if (code == ZERO) off else !off && anc?.mode == code
            ToggleButton(
                checked = checked,
                onCheckedChange = {
                    when (code) {
                        ZERO -> onOff(true)
                        Codes.ANC_ON -> onSet(code, anc?.level?.takeIf { anc.mode == code && !off } ?: 100)
                        else -> onSet(code, 100)
                    }
                },
                enabled = enabled,
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.weight(if (code == Codes.ANC_TRANSPARENT) 1.6f else 1f).semantics { role = Role.RadioButton },
            ) {
                // Five buttons: shrink the text instead of clipping "Transparenz"
                BasicText(
                    label,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(color = LocalContentColor.current),
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = MaterialTheme.typography.labelMedium.fontSize),
                )
            }
        }
    }
    // Same height for every mode, so switching does not move the cards below (PRD)
    Column(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(top = 12.dp)) {
        if (anc?.mode == Codes.ANC_ON && !off) {
            // Local value while dragging; the command goes out once on release. 0 is its own mode, so the slider starts at 1.
            var level by remember(anc.level) { mutableFloatStateOf(anc.level.toFloat()) }
            Text("Stärke ${level.toInt()} %", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = level,
                onValueChange = { level = it },
                onValueChangeFinished = { onSet(Codes.ANC_ON, level.toInt()) },
                valueRange = 1f..100f,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = "ANC-Stärke" },
            )
        } else {
            Text(
                when {
                    off -> "0 % Geräuschreduzierung. Einen echten Aus-Modus haben die AIR+ 3 nicht."
                    !enabled -> "Verbinde die Earbuds, um den Modus zu ändern."
                    else -> "Die Stärke lässt sich nur im Modus ANC einstellen."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Pseudo mode code for the "0 %" segment (sent as ANC at strength 0). */
private const val ZERO = -1

@Composable
internal fun EqCard(e: EarbudState, enabled: Boolean, onSet: (Int) -> Unit, onCustom: (Int, Int) -> Unit) = SectionCard("Klang") {
    // Until the earbuds list their presets, leave out the custom EQ (most don't offer it), so it does not flash and vanish
    val presets = Codes.eqPresets.filterKeys { if (e.eqPresets.isEmpty()) it != Codes.EQ_CUSTOM else it in e.eqPresets }
    for ((id, label) in presets) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .selectable(selected = e.eqPreset == id, enabled = enabled, role = Role.RadioButton) { onSet(id) }
                .padding(vertical = 4.dp),
        ) {
            RadioButton(selected = e.eqPreset == id, onClick = null, enabled = enabled)
            Spacer(Modifier.width(8.dp))
            Text(label)
        }
    }
    if (e.eqPreset == Codes.EQ_CUSTOM) {
        val (bass, treble) = e.eqCustom ?: (0 to 0)
        LevelSlider("Bass", bass, enabled) { onCustom(it, treble) }
        LevelSlider("Höhen", treble, enabled) { onCustom(bass, it) }
    }
}

/** One custom EQ band, 7 steps from -3 to +3; sends once on release. */
@Composable
internal fun LevelSlider(label: String, value: Int, enabled: Boolean, onSet: (Int) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val shown = v.roundToInt()
    Text(
        "$label ${if (shown > 0) "+$shown" else "$shown"}",
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(top = 8.dp),
    )
    Slider(
        value = v,
        onValueChange = { v = it },
        onValueChangeFinished = { if (v.roundToInt() != value) onSet(v.roundToInt()) },
        valueRange = -3f..3f,
        steps = 5,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = label },
    )
}
