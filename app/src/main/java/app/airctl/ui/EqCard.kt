package app.airctl.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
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
 * Sound on the Audio tab: bass/treble on top, a circle of lines bent by the curve (glides on change), the presets as
 * a connected button group, a one-line description; with the custom EQ its two sliders.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EqCard(e: EarbudState, enabled: Boolean, onSet: (Int) -> Unit, onCustom: (Int, Int) -> Unit) = SectionCard(null) {
    // Custom only when these earbuds list it (AIR+ 3 usually do not, docs/PROTOCOL.md)
    val presets = Codes.eqPresets.filter { if (e.eqPresets.isEmpty()) it != Codes.EQ_CUSTOM else it in e.eqPresets }
    val preset = e.eqPreset
    val (bass, treble) = if (preset == Codes.EQ_CUSTOM) e.eqCustom ?: (0 to 0) else PRESET_LEVELS[preset] ?: (0 to 0)

    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
        Level(stringResource(R.string.audio_eq_bass), bass)
        Level(stringResource(R.string.audio_eq_treble), treble)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SoundCurve(bass, treble, Modifier.widthIn(max = 240.dp).fillMaxWidth(0.7f).padding(vertical = 12.dp))
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier.fillMaxWidth(),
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
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) { Text(stringResource(SHORT.getValue(id)), maxLines = 1) }
        }
    }
    preset?.let { DESC[it] }?.let {
        Text(
            stringResource(it),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
    if (preset == Codes.EQ_CUSTOM) {
        LevelSlider(stringResource(R.string.audio_eq_bass), bass, enabled) { onCustom(it, treble) }
        LevelSlider(stringResource(R.string.audio_eq_treble), treble, enabled) { onCustom(bass, it) }
    }
}

@Composable
private fun Level(label: String, value: Int) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(if (value > 0) "+$value" else "$value", style = MaterialTheme.typography.titleLarge)
}

/**
 * Horizontal lines inside a circle, bent by an S-curve from the bass level (left) to the treble level (right):
 * flat for neutral, raised on the side that is boosted. The middle line is drawn stronger. Decorative (the numbers
 * above say the same), so hidden from TalkBack.
 */
@Composable
private fun SoundCurve(bass: Int, treble: Int, modifier: Modifier) {
    val b by animateFloatAsState(bass.toFloat(), tween(300), label = "bass")
    val t by animateFloatAsState(treble.toFloat(), tween(300), label = "treble")
    val strong = MaterialTheme.colorScheme.primary
    val thin = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    Canvas(modifier.aspectRatio(1f).clearAndSetSemantics {}) {
        val r = size.minDimension / 2
        val c = Offset(size.width / 2, size.height / 2)
        val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
        val lines = 27
        val gap = size.height / (lines + 1)
        clipPath(circle) {
            for (i in 1..lines) {
                val y0 = i * gap
                // Bend most in the middle, fading towards the top and bottom edge
                val weight = 1f - kotlin.math.abs(y0 - c.y) / r
                val path = Path()
                val steps = 48
                for (s in 0..steps) {
                    val x = size.width * s / steps
                    val u = s.toFloat() / steps
                    val smooth = u * u * (3 - 2 * u)
                    val level = b + (t - b) * smooth // −3..+3, positive = boosted = line goes up
                    val y = y0 - level / 3f * r * 0.32f * weight
                    if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                val middle = i == (lines + 1) / 2
                drawPath(path, if (middle) strong else thin, style = Stroke(width = if (middle) 3.dp.toPx() else 1.2.dp.toPx()))
            }
        }
    }
}
