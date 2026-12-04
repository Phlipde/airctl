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
import androidx.compose.foundation.layout.widthIn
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
    // Always two lines, so the presets below stay put when the text changes
    Text(
        listOfNotNull(DESC[e.eqPreset]?.let { stringResource(it) }, stringResource(R.string.home_eq_levels, signed(bass), signed(treble))).joinToString("\n"),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        minLines = 2,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    SoundCurve(bass, treble, 72.dp)
    Spacer(Modifier.height(8.dp))
    ChoiceRow(presets, e.eqPreset, enabled, onSet) { res.eqName(it) }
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
