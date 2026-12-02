package app.airctl.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.animation.core.animateFloatAsState
import app.airctl.protocol.LowBattery
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import app.airctl.Earbuds
import app.airctl.UiState
import android.content.Intent
import android.provider.Settings
import app.airctl.EarbudsService
import app.airctl.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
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
import app.airctl.protocol.CaseReading
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture
import app.airctl.protocol.heroImage
import app.airctl.vendorImage
import app.airctl.protocol.color
import app.airctl.protocol.meshHours
import app.airctl.protocol.MESH_REMIND_HOURS
import kotlin.math.roundToInt

/** Akku tab: the values in a normal card (the picture lives on the overview only). */
@Composable
internal fun BatteryCard(e: EarbudState, caseReading: CaseReading?, enabled: Boolean) =
    SectionCard(null) { BatteryRow(e, caseReading, enabled) } // no "Battery" title on the Battery tab

/**
 * One picture of the whole set that follows the wear state (bud in case, out, missing, lid closed). Its height comes
 * from [modifier] (the overview gives it whatever space is left); nothing is drawn without vendor pictures.
 */
@Composable
internal fun HeroImage(e: EarbudState, enabled: Boolean, modifier: Modifier) {
    val hero = vendorImage(e.heroImage(enabled), e.color)
    if (hero == 0) return
    // The vendor pictures place the case off-centre when one bud is out; shift each so the case stays in the
    // middle, above the case column, and the loose bud sits towards its own side
    val shift = heroShift[e.heroImage(enabled)] ?: 0f
    // No crossfade: two half-transparent pictures make the moving bud flicker; the case stays put, so a plain swap is calm
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Image(
            painterResource(hero),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxHeight().aspectRatio(932f / 720f).graphicsLayer { translationX = shift * size.width },
        )
    }
}

/** Left · Case · Right with level, wear state and charging. */
@Composable
internal fun BatteryRow(e: EarbudState, caseReading: CaseReading?, enabled: Boolean) {
    val res = LocalResources.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Without a connection the buds' values say nothing: "getrennt" instead of a bare dash
        BatteryValue(res.side("L"), e.left.takeIf { enabled }, Modifier.weight(1f), if (enabled) e.leftStatus?.let { res.budStatus(it) } else stringResource(R.string.battery_disconnected), stale = !enabled)
        CaseValue(e, caseReading, enabled, Modifier.weight(1f))
        BatteryValue(res.side("R"), e.right.takeIf { enabled }, Modifier.weight(1f), if (enabled) e.rightStatus?.let { res.budStatus(it) } else stringResource(R.string.battery_disconnected), stale = !enabled)
    }
}

/** Horizontal shift (share of picture width) that centres the case; measured on the 932×720 vendor pictures. */
private val heroShift = mapOf("lincase" to 0.139f, "lincaseclose" to 0.139f, "rincase" to -0.139f, "rincaseclose" to -0.139f)

/** Resource id of an optional manufacturer image in the earbuds' colour (0 if this build has none). */
@Composable
internal fun vendorImage(name: String, color: String?): Int {
    val ctx = LocalContext.current
    return remember(name, color) { if (color != null) vendorImage(ctx, name, color) else vendorImage(ctx, name) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BatteryValue(label: String, b: Battery?, modifier: Modifier, where: String?, stale: Boolean = false) {
    val res = LocalResources.current
    // TalkBack: one stop per value ("Links, 96 %, im Ohr") instead of three
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        // A new value rolls in (falling level from above, rising from below), so an update is noticed without a flash
        AnimatedContent(
            b?.percent,
            transitionSpec = {
                val up = (targetState ?: 0) > (initialState ?: 0)
                (slideInVertically(tween(150)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(150))) togetherWith
                    (slideOutVertically(tween(150)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(100)))
            },
            label = "percent",
        ) { p ->
            Text(
                p?.let { res.percent(it) } ?: "–",
                style = MaterialTheme.typography.headlineSmall,
                color = if (stale) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
        // Level bar: wavy only while charging (the wave means "lädt", it is not decoration), flat otherwise.
        // Same height with or without a value, so nothing below moves when data arrives
        // The bar repeats the percent above, so it stays silent for TalkBack
        Box(Modifier.padding(vertical = 4.dp).width(56.dp).height(WavyProgressIndicatorDefaults.LinearContainerHeight).clearAndSetSemantics {}) {
            if (b != null) {
                val level by animateFloatAsState(b.percent / 100f, label = "level")
                val charging = b.charging && !stale
                LinearWavyProgressIndicator(
                    progress = { level },
                    modifier = Modifier.fillMaxSize(),
                    color = when {
                        stale -> MaterialTheme.colorScheme.outline
                        b.percent <= LowBattery.LOW && !b.charging -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    },
                    // Calm: a low, slowly drifting ripple, not a full swing (DESIGN.md: ruhig, kein Gaming-Look)
                    amplitude = { if (charging) 0.4f else 0f },
                    waveSpeed = 10.dp,
                )
            }
        }
        val info = listOfNotNull(where, stringResource(R.string.battery_charging).takeIf { b?.charging == true && !stale }).joinToString(" · ")
        // "im Ohr" → "im Case": quick crossfade instead of a jump
        Crossfade(info, animationSpec = tween(150), label = "where") {
            if (it.isNotEmpty()) Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = if (stale) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Case: current only with a bud inside; otherwise the last such value with its age, never a made-up 0 % (PRD 6.4). */
@Composable
private fun CaseValue(e: EarbudState, reading: CaseReading?, connected: Boolean, modifier: Modifier) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(60_000)
            value = System.currentTimeMillis()
        }
    }
    val res = LocalResources.current
    val caseName = stringResource(R.string.case_label)
    when {
        connected && e.caseLive && e.case != null -> BatteryValue(caseName, e.case, modifier, stringResource(R.string.battery_current))
        // Taken within the last 2 minutes (BLE advertisement with the lid open, or a bud in the case): still current.
        // Readings are refreshed at least once a minute and this clock ticks once a minute, so 2 min avoids flicker
        reading != null && now - reading.at < 120_000 -> BatteryValue(caseName, reading.battery, modifier, stringResource(R.string.battery_current))
        // Muted colour already says "old"; the age alone keeps the column on one line
        reading != null -> BatteryValue(caseName, reading.battery, modifier, res.ageText(reading.at, now), stale = true)
        else -> BatteryValue(caseName, null, modifier, stringResource(R.string.battery_unavailable), stale = true)
    }
}
