package app.airctl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.airctl.R
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import kotlin.math.roundToInt

private val ICONS = mapOf(
    Codes.ANC_TRANSPARENT to R.drawable.ic_mode_transparent,
    Codes.ANC_ON to R.drawable.ic_mode_anc,
    Codes.ANC_AUTO to R.drawable.ic_mode_auto,
    Codes.ANC_SPORT to R.drawable.ic_mode_sport,
)
private val INFO = mapOf(
    Codes.ANC_TRANSPARENT to R.string.home_noise_transparent,
    Codes.ANC_ON to R.string.home_noise_anc,
    Codes.ANC_AUTO to R.string.home_noise_auto,
    Codes.ANC_SPORT to R.string.home_noise_sport,
)

/**
 * Noise control on the home page and behind the Quick Settings tile. The strength belongs to ANC only (the earbuds
 * report their own value in the other modes), so its slider is there only then; strength 0 stands in for "off".
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NoiseControls(e: EarbudState, enabled: Boolean, onSet: (Int, Int) -> Unit) = Column {
    val res = LocalResources.current
    val anc = e.anc
    // "Transparency" is much longer than the other names
    ChoiceRow(Codes.ancModes, anc?.mode, enabled, 72.dp, onSelect = { onSet(it, 100) }, firstWeight = 1.35f) { mode ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(ICONS.getValue(mode)), contentDescription = null)
            // Shrinks only with a large system font, instead of clipping "Transparenz"
            BasicText(
                if (mode == Codes.ANC_ON) stringResource(R.string.audio_anc_short) else res.ancMode(mode),
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(color = LocalContentColor.current),
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = MaterialTheme.typography.labelMedium.fontSize),
            )
        }
    }
    AnimatedVisibility(
        anc?.mode == Codes.ANC_ON,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        exit = fadeOut(tween(100)) + shrinkVertically(tween(200)),
    ) { Strength(anc?.level ?: 0, enabled) { onSet(Codes.ANC_ON, it) } }
    anc?.let { INFO[it.mode] }?.let {
        Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    }
}

/** Sends once on release: every step in between would be its own command. */
@Composable
private fun Strength(level: Int, enabled: Boolean, onSet: (Int) -> Unit) {
    val res = LocalResources.current
    val desc = stringResource(R.string.audio_anc_strength_desc)
    val slider = remember(level) { SliderState(level.toFloat(), trackRange = 0f..100f) }
    Column(Modifier.padding(top = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.home_strength), style = MaterialTheme.typography.labelLarge)
            Text(res.ancLevel(slider.value.roundToInt()), style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            state = slider,
            onValueChange = { slider.value = it },
            onValueChangeFinished = { slider.value.roundToInt().let { if (it != level) onSet(it) } },
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = desc },
        )
    }
}
