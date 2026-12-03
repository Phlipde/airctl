package app.airctl.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.airctl.R
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import kotlin.math.roundToInt

/**
 * Bass/treble of the fixed presets as the official app's sound screen shows them (display only; the earbuds get
 * just the preset number). Custom: the stored levels.
 */
private val PRESET_LEVELS = mapOf(0x00 to (0 to 0), 0x09 to (2 to -1), 0x0A to (-1 to 2))
private val DESC = mapOf(0x00 to R.string.eq_desc_natural, 0x09 to R.string.eq_desc_bass, 0x0A to R.string.eq_desc_vocal, Codes.EQ_CUSTOM to R.string.eq_desc_custom)

private val EarbudState.levels get() = if (eqPreset == Codes.EQ_CUSTOM) eqCustom ?: (0 to 0) else PRESET_LEVELS[eqPreset] ?: (0 to 0)

/** Home: the curve and the presets; bass and treble themselves are set on the equalizer page. */
@Composable
internal fun SoundCard(e: EarbudState, enabled: Boolean, onSet: (Int) -> Unit, onEqualizer: () -> Unit) = SectionCard(null) {
    val res = LocalResources.current
    // Custom is always offered (user's wish); earbuds that do not list it may ignore it, the read-back then shows that
    val presets = Codes.eqPresets.filter { e.eqPresets.isEmpty() || it in e.eqPresets || it == Codes.EQ_CUSTOM }
    val (bass, treble) = e.levels
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.audio_eq_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
        TextButton(onClick = onEqualizer) {
            Text(stringResource(R.string.home_equalizer))
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
    SoundCurve(bass, treble, 72.dp)
    Spacer(Modifier.height(8.dp))
    ChoiceRow(presets, e.eqPreset, enabled, onSet) { res.eqName(it) }
    Text(
        listOfNotNull(DESC[e.eqPreset]?.let { stringResource(it) }, stringResource(R.string.home_eq_levels, signed(bass), signed(treble))).joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp),
    )
}

/** Bass and treble by hand; moving one of them switches the earbuds to the custom sound. */
@Composable
internal fun EqualizerCard(e: EarbudState, enabled: Boolean, onCustom: (Int, Int) -> Unit) = SectionCard(null) {
    val levels = e.levels
    var draft by remember(levels) { mutableStateOf(levels) }
    SoundCurve(draft.first, draft.second, 160.dp)
    LevelSlider(stringResource(R.string.audio_eq_bass), draft.first, levels, enabled, { draft = it to draft.second }) { if (draft != levels) onCustom(draft.first, draft.second) }
    LevelSlider(stringResource(R.string.audio_eq_treble), draft.second, levels, enabled, { draft = draft.first to it }) { if (draft != levels) onCustom(draft.first, draft.second) }
    if (e.eqPreset != Codes.EQ_CUSTOM) HintText(stringResource(R.string.home_eq_switches))
    if (e.eqPresets.isNotEmpty() && Codes.EQ_CUSTOM !in e.eqPresets) HintText(stringResource(R.string.eq_custom_unlisted))
}

@Composable
private fun LevelSlider(label: String, value: Int, confirmed: Any, enabled: Boolean, onChange: (Int) -> Unit, onDone: () -> Unit) = Column(Modifier.padding(top = 16.dp)) {
    // Not keyed by the value: a new state per step would end the drag
    val slider = remember(confirmed) { SliderState(value.toFloat(), steps = 5, trackRange = -3f..3f) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Text(signed(value), style = MaterialTheme.typography.titleMedium)
    }
    Slider(
        state = slider,
        onValueChange = { slider.value = it; onChange(it.roundToInt()) },
        onValueChangeFinished = onDone,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = label },
    )
}

/** Bass on the left, treble on the right, the middle stays: that is all these earbuds can change. */
@Composable
private fun SoundCurve(bass: Int, treble: Int, height: Dp) = Column(Modifier.padding(bottom = 12.dp)) {
    val b by animateFloatAsState(bass.toFloat(), tween(300), label = "bass")
    val t by animateFloatAsState(treble.toFloat(), tween(300), label = "treble")
    val line = MaterialTheme.colorScheme.primary
    val axis = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val mid = size.height / 2
        val step = (mid - 4.dp.toPx()) / 3
        drawLine(axis, Offset(0f, mid), Offset(size.width, mid), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
        val curve = Path()
        for (i in 0..64) {
            val u = i / 64f
            val y = mid - step * (b * (1 - smooth((u - 0.1f) / 0.35f)) + t * smooth((u - 0.55f) / 0.35f))
            if (i == 0) curve.moveTo(0f, y) else curve.lineTo(u * size.width, y)
        }
        drawPath(curve, line, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        for (label in listOf(R.string.audio_eq_bass, R.string.home_eq_mids, R.string.audio_eq_treble)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun smooth(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

private fun signed(v: Int) = if (v > 0) "+$v" else if (v < 0) "−${-v}" else "0"
