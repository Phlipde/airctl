package app.airctl.ui

import android.content.res.Resources
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import app.airctl.R
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.airctl.BatteryHistory
import app.airctl.BatterySample
import app.airctl.UiState
import app.airctl.airApp
import app.airctl.protocol.Battery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

private const val HOUR = 3_600_000L
private val RANGES = listOf(R.string.battery_range_6h to 6 * HOUR, R.string.battery_range_24h to 24 * HOUR, R.string.battery_range_7d to 7 * 24 * HOUR, R.string.battery_range_30d to 30 * 24 * HOUR)
private fun Resources.names() = listOf(side("L"), side("R"), getString(R.string.case_label))
private val PICKS = listOf<(BatterySample) -> Battery?>({ it.left }, { it.right }, { it.case })
private val zone = ZoneId.systemDefault()
private val hm = DateTimeFormatter.ofPattern("HH:mm")
private val dayHm = DateTimeFormatter.ofPattern("EE HH:mm")
private val day = DateTimeFormatter.ofPattern("EE")
private val date = DateTimeFormatter.ofPattern("d.M.")

/** Per-bud time left / runtime on top, then the history chart (touch to read values), and the battery-saving query switch. */
@Composable
internal fun BatteryStatsCard(state: UiState) = SectionCard(stringResource(R.string.battery_history_title)) {
    val res = LocalResources.current
    val names = res.names()
    val history = LocalContext.current.airApp.batteryHistory
    var range by remember { mutableIntStateOf(1) }
    // First read right away (small file, at most 256 KB): loading it only in the background let the card render
    // without chart and summary first and then push the page down (user); later updates still load in the background
    var all by remember { mutableStateOf(history.load(System.currentTimeMillis() - BatteryHistory.KEEP_MS)) }
    var samples by remember { mutableStateOf(all.filter { it.time >= System.currentTimeMillis() - RANGES[range].second }) }
    val e = state.earbuds
    val span = RANGES[range].second
    // Reload whenever a new value arrived (the app writes it to the history at the same time)
    LaunchedEffect(range, e.left, e.right, e.case) {
        withContext(Dispatchers.IO) {
            all = history.load(System.currentTimeMillis() - BatteryHistory.KEEP_MS)
        }
        samples = all.filter { it.time >= System.currentTimeMillis() - span }
    }
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.outline)

    // The answer first (time left per bud, over all 30 days), the chart as evidence below; independent of the chosen range
    if (all.size >= 2) for (line in res.summary(all, e.left, e.right)) {
        Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
    }
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        RANGES.forEachIndexed { i, (labelRes, _) ->
            SegmentedButton(
                selected = range == i,
                onClick = { range = i },
                shape = SegmentedButtonDefaults.itemShape(i, RANGES.size),
                icon = {},
            ) { Text(stringResource(labelRes), style = MaterialTheme.typography.labelMedium) }
        }
    }
    if (samples.size < 2) {
        // Older data outside the chosen range: say so instead of "too little data" (PRD: gaps stay visible)
        val last = all.lastOrNull()?.takeIf { all.size >= 2 && samples.size < 2 }
        Text(
            if (last != null) stringResource(R.string.battery_no_data_in_range, Instant.ofEpochMilli(last.time).atZone(zone).format(dayHm))
            else stringResource(R.string.battery_too_little_data),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 12.dp),
        )
    } else {
        BatteryChart(samples, span, colors, res.chartDescription(samples))
        Row(verticalAlignment = Alignment.CenterVertically) {
            names.forEachIndexed { i, name ->
                Box(Modifier.size(8.dp).background(colors[i], CircleShape))
                Text(name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp, end = 12.dp))
            }
            Box(Modifier.size(width = 12.dp, height = 6.dp).background(colors[0].copy(alpha = CHARGE_ALPHA), CircleShape))
            Text(stringResource(R.string.battery_charging), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
        }
    }
}

private const val CHARGE_ALPHA = 0.55f

/** Screen reader text for the chart: each bud's first and last value in the range (PRD: no info by graphics only). */
private fun Resources.chartDescription(samples: List<BatterySample>): String {
    val names = names()
    return getString(
        R.string.battery_chart_desc,
        getQuantityString(R.plurals.battery_readings, samples.size, samples.size),
        PICKS.indices.mapNotNull { i ->
            val v = samples.mapNotNull(PICKS[i])
            if (v.isEmpty()) null else getString(R.string.battery_chart_side, names[i], v.first().percent, percent(v.last().percent))
        }.joinToString(", "),
    )
}

/** One line per bud: current drain with remaining and full runtime, else the last finished discharge. */
private fun Resources.summary(samples: List<BatterySample>, left: Battery?, right: Battery?): List<String> {
    val lines = listOf(Triple(side("L"), PICKS[0], left), Triple(side("R"), PICKS[1], right)).mapNotNull { (name, pick, now) ->
        val d = BatteryHistory.discharge(samples, pick)?.takeIf { now?.charging != true }
        val prev = BatteryHistory.previousDischarge(samples, pick)
        val charged = BatteryHistory.lastCharged(samples, pick)
        when {
            d != null -> {
                // Range from the fit error, so a short or noisy discharge shows how rough the estimate is
                // The answer first (time left), the measurement behind it last and quieter in wording
                if (now != null) {
                    val (lo, hi) = d.remaining(now.percent)
                    getString(
                        R.string.battery_drain_with_rest, name, hours(now.percent / d.perHour), hours(lo),
                        hi?.let { hours(it) } ?: getString(R.string.battery_open), hours(100 / d.perHour), when_(d.since),
                    )
                } else getString(R.string.battery_drain, name, hours(100 / d.perHour), when_(d.since))
            }
            prev != null -> getString(
                if (now?.charging == true) R.string.battery_prev_charging else R.string.battery_prev,
                name, hours(100 / prev.perHour), when_(prev.since), when_(prev.until, short = true), prev.fromPercent, percent(prev.toPercent),
            )
            now?.charging == true -> getString(R.string.battery_side_charging, name)
            charged != null -> getString(R.string.battery_last_charged, name, when_(charged))
            else -> null
        }
    }
    return lines.ifEmpty { listOf(getString(R.string.battery_no_discharge)) }
}

/** "45 min" below an hour, else "5.2 h" (decimal separator of the app language). */
internal fun Resources.hoursNumber(h: Double) = getString(R.string.battery_duration_h, "%.1f".format(configuration.locales[0], h))

private fun Resources.hours(h: Double) = if (h < 1) getString(R.string.battery_duration_min, (h * 60).roundToInt()) else hoursNumber(h)

/** Clock time today (or [short]: always), else weekday + time. */
private fun when_(t: Long, short: Boolean = false): String {
    val z = Instant.ofEpochMilli(t).atZone(zone)
    return z.format(if (short || z.toLocalDate() == java.time.LocalDate.now(zone)) hm else dayHm)
}
