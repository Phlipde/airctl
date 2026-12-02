package app.airctl.ui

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

@Composable
internal fun BatteryCard(e: EarbudState, caseReading: CaseReading?, enabled: Boolean, showImage: Boolean = true) {
    // Overview: no card, the picture sits on the page background and flows on from the header. Akku tab: a normal card
    if (showImage) Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) { BatteryContent(e, caseReading, enabled, true) }
    else SectionCard(stringResource(R.string.battery_title)) { BatteryContent(e, caseReading, enabled, false) }
}

@Composable
private fun BatteryContent(e: EarbudState, caseReading: CaseReading?, enabled: Boolean, showImage: Boolean) {
    // One picture of the whole set that follows the wear state (bud in case, out, missing, lid closed)
    val hero = if (showImage) vendorImage(e.heroImage(enabled), e.color) else 0
    if (hero != 0) {
        // The vendor pictures place the case off-centre when one bud is out; shift each so the case stays in the
        // middle, above the case column, and the loose bud sits towards its own side
        val shift = heroShift[e.heroImage(enabled)] ?: 0f
        // No crossfade: two half-transparent pictures make the moving bud flicker; the case stays put, so a plain swap is calm
        Box(Modifier.fillMaxWidth().height(156.dp).padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
            Image(
                painterResource(hero),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxHeight().aspectRatio(932f / 720f).graphicsLayer { translationX = shift * size.width },
            )
        }
    }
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
        Text(
            b?.let { res.percent(it.percent) } ?: "–",
            style = MaterialTheme.typography.headlineSmall,
            color = if (stale) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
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
        if (info.isNotEmpty()) Text(
            info,
            style = MaterialTheme.typography.labelSmall,
            color = if (stale) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        )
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
        // Muted colour already says "old"; the age alone keeps the column on one line
        reading != null -> BatteryValue(caseName, reading.battery, modifier, res.ageText(reading.at, now), stale = true)
        else -> BatteryValue(caseName, null, modifier, stringResource(R.string.battery_unavailable), stale = true)
    }
}
