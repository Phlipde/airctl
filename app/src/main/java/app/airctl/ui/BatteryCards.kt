package app.airctl.ui

import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.animation.core.animateFloatAsState
import app.airctl.protocol.LowBattery
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.animation.Crossfade
import androidx.compose.ui.layout.ContentScale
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
import app.airctl.protocol.ageText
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BatteryCard(e: EarbudState, caseReading: CaseReading?, enabled: Boolean, onRefresh: () -> Unit, showImage: Boolean = true) = SectionCard(if (showImage) null else "Akku") {
    // One picture of the whole set that follows the wear state (bud in case, out, missing, lid closed); on the
    // overview the picture is the heading, so the card has no title
    val hero = if (showImage) vendorImage(e.heroImage(enabled), e.color) else 0
    if (hero != 0) {
        // A soft Material shape in the container colour carries the picture (DESIGN.md: warmth through Material
        // means). Shape and box stay still and centred; only the picture crossfades when the wear state changes
        Box(Modifier.fillMaxWidth().height(128.dp).padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(120.dp).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), MaterialShapes.Cookie9Sided.toShape()))
            Crossfade(hero, label = "hero", modifier = Modifier.fillMaxSize()) { id ->
                Image(
                    painterResource(id),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Without a connection the buds' values say nothing: "getrennt" instead of a bare dash
        BatteryValue("Links", e.left.takeIf { enabled }, Modifier.weight(1f), if (enabled) e.leftStatus?.label else "getrennt", stale = !enabled)
        BatteryValue("Rechts", e.right.takeIf { enabled }, Modifier.weight(1f), if (enabled) e.rightStatus?.label else "getrennt", stale = !enabled)
        CaseValue(e, caseReading, enabled, Modifier.weight(1f))
    }
    if (enabled) TextButton(onClick = onRefresh) { Text("Aktualisieren") }
}

/** Resource id of an optional manufacturer image in the earbuds' colour (0 if this build has none). */
@Composable
internal fun vendorImage(name: String, color: String?): Int {
    val ctx = LocalContext.current
    return remember(name, color) { if (color != null) vendorImage(ctx, name, color) else vendorImage(ctx, name) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BatteryValue(label: String, b: Battery?, modifier: Modifier, where: String?, stale: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(
            b?.let { "${it.percent} %" } ?: "–",
            style = MaterialTheme.typography.headlineSmall,
            color = if (stale) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
        // Level bar: wavy only while charging (the wave means "lädt", it is not decoration), flat otherwise.
        // Same height with or without a value, so nothing below moves when data arrives
        Box(Modifier.padding(vertical = 4.dp).width(56.dp).height(WavyProgressIndicatorDefaults.LinearContainerHeight)) {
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
        val info = listOfNotNull(where, "lädt".takeIf { b?.charging == true && !stale }).joinToString(" · ")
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
    when {
        connected && e.caseLive && e.case != null -> BatteryValue("Case", e.case, modifier, "aktuell")
        // Muted colour already says "old"; the age alone keeps the column on one line
        reading != null -> BatteryValue("Case", reading.battery, modifier, ageText(reading.at, now), stale = true)
        else -> BatteryValue("Case", null, modifier, "nicht verfügbar", stale = true)
    }
}
