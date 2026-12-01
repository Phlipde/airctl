package app.airctl.ui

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
private val RANGES = listOf("6 h" to 6 * HOUR, "24 h" to 24 * HOUR, "7 Tage" to 7 * 24 * HOUR, "30 Tage" to 30 * 24 * HOUR)
private val NAMES = listOf("Links", "Rechts", "Case")
private val PICKS = listOf<(BatterySample) -> Battery?>({ it.left }, { it.right }, { it.case })
private val zone = ZoneId.systemDefault()
private val hm = DateTimeFormatter.ofPattern("HH:mm")
private val dayHm = DateTimeFormatter.ofPattern("EE HH:mm", Locale.GERMAN)
private val day = DateTimeFormatter.ofPattern("EE", Locale.GERMAN)
private val date = DateTimeFormatter.ofPattern("d.M.")

/** Battery history chart (touch to read values), per-bud drain / runtime, and the battery-saving query switch. */
@Composable
internal fun BatteryStatsCard(state: UiState, onSaverChange: (Boolean) -> Unit) = SectionCard("Akku-Verlauf") {
    val history = LocalContext.current.airApp.batteryHistory
    var range by remember { mutableIntStateOf(1) }
    var samples by remember { mutableStateOf(emptyList<BatterySample>()) }
    var all by remember { mutableStateOf(emptyList<BatterySample>()) }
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

    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        RANGES.forEachIndexed { i, (label, _) ->
            SegmentedButton(
                selected = range == i,
                onClick = { range = i },
                shape = SegmentedButtonDefaults.itemShape(i, RANGES.size),
                icon = {},
            ) { Text(label, style = MaterialTheme.typography.labelMedium) }
        }
    }
    if (samples.size < 2) {
        // Older data outside the chosen range: say so instead of "too little data" (PRD: gaps stay visible)
        val last = all.lastOrNull()?.takeIf { all.size >= 2 && samples.size < 2 }
        Text(
            if (last != null) "In diesem Zeitraum keine Messwerte. Letzter Wert: " +
                Instant.ofEpochMilli(last.time).atZone(zone).format(dayHm) + ". Längeren Zeitraum wählen."
            else "Noch zu wenig Daten. Der Verlauf füllt sich, solange die App mit den Earbuds verbunden ist " +
                "(mit „Hintergrund“ auch bei geschlossener App).",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 12.dp),
        )
    } else {
        BatteryChart(samples, span, colors, chartDescription(samples))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NAMES.forEachIndexed { i, name ->
                Box(Modifier.size(8.dp).background(colors[i], CircleShape))
                Text(name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp, end = 12.dp))
            }
            Box(Modifier.size(width = 12.dp, height = 6.dp).background(colors[0].copy(alpha = CHARGE_ALPHA), CircleShape))
            Text("lädt", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
        }
        for (line in summary(all, e.left, e.right)) {
            Text(line, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
        }
    }
    SettingRow(
        "Akkuschonend abfragen",
        "An: nur die Werte, die die Earbuds bei jeder Änderung selbst melden. Aus: zusätzlich jede Minute nachfragen " +
            "(dichterer Verlauf, etwas mehr Verbrauch).",
        state.batterySaver, onSaverChange,
    )
}

private const val CHARGE_ALPHA = 0.55f

/** Screen reader text for the chart: each bud's first and last value in the range (PRD: no info by graphics only). */
private fun chartDescription(samples: List<BatterySample>) = "Akku-Verlauf, ${samples.size} Messwerte. " +
    PICKS.indices.mapNotNull { i ->
        val v = samples.mapNotNull(PICKS[i])
        if (v.isEmpty()) null else "${NAMES[i]} von ${v.first().percent} auf ${v.last().percent} %"
    }.joinToString(", ")

/** One line per bud: current drain with remaining and full runtime, else the last finished discharge. */
private fun summary(samples: List<BatterySample>, left: Battery?, right: Battery?): List<String> {
    val lines = listOf(Triple("Links", PICKS[0], left), Triple("Rechts", PICKS[1], right)).mapNotNull { (name, pick, now) ->
        val d = BatteryHistory.discharge(samples, pick)?.takeIf { now?.charging != true }
        val prev = BatteryHistory.previousDischarge(samples, pick)
        val charged = BatteryHistory.lastCharged(samples, pick)
        when {
            d != null -> {
                // Range from the fit error, so a short or noisy discharge shows how rough the estimate is
                // The answer first (time left), the measurement behind it last and quieter in wording
                val rest = now?.let { b ->
                    val (lo, hi) = d.remaining(b.percent)
                    "reicht noch ca. ${hours(b.percent / d.perHour)} (${hours(lo)} – ${hi?.let(::hours) ?: "offen"}), "
                }.orEmpty()
                "$name: ${rest}eine volle Ladung hält ca. ${hours(100 / d.perHour)} (gemessen seit ${when_(d.since)})"
            }
            prev != null -> (if (now?.charging == true) "$name lädt. " else "$name: ") +
                "Eine volle Ladung hält ca. ${hours(100 / prev.perHour)} " +
                "(zuletzt ${when_(prev.since)}–${when_(prev.until, short = true)}, ${prev.fromPercent} → ${prev.toPercent} %)"
            now?.charging == true -> "$name: lädt"
            charged != null -> "$name: zuletzt geladen ${when_(charged)}"
            else -> null
        }
    }
    return lines.ifEmpty { listOf("Verbrauch: noch keine Entladephase von mindestens 30 Minuten aufgezeichnet.") }
}


private fun hours(h: Double) = if (h < 1) "${(h * 60).roundToInt()} min" else "${"%.1f".format(Locale.GERMAN, h)} h"

/** Clock time today (or [short]: always), else weekday + time. */
private fun when_(t: Long, short: Boolean = false): String {
    val z = Instant.ofEpochMilli(t).atZone(zone)
    return z.format(if (short || z.toLocalDate() == java.time.LocalDate.now(zone)) hm else dayHm)
}
