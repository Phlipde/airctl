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
    var picked by remember { mutableStateOf<Long?>(null) }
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
                onClick = { range = i; picked = null },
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
        // Touched point: values at that time, else the legend
        val at = picked?.let { t -> samples.lastOrNull { it.time <= t } }
        Text(
            if (picked != null) {
                Instant.ofEpochMilli(picked!!).atZone(zone).format(if (span > 24 * HOUR) dayHm else hm) + "  " +
                    PICKS.indices.joinToString("  ·  ") { i -> "${NAMES[i].first()} " + (at?.let(PICKS[i])?.let { "${it.percent} %" + if (it.charging) " ⚡︎" else "" } ?: "–") }
            } else "Zum Ablesen ins Diagramm tippen oder wischen",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        Chart(samples, span, colors, picked) { picked = it }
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
/** Charging intervals closer than this become one band. */
private const val MERGE_MS = 10L * 60 * 1000

/** Screen reader text for the chart: each bud's first and last value in the range (PRD: no info by graphics only). */
private fun chartDescription(samples: List<BatterySample>) = "Akku-Verlauf, ${samples.size} Messwerte. " +
    PICKS.indices.mapNotNull { i ->
        val v = samples.mapNotNull(PICKS[i])
        if (v.isEmpty()) null else "${NAMES[i]} von ${v.first().percent} auf ${v.last().percent} %"
    }.joinToString(", ")

@Composable
private fun Chart(samples: List<BatterySample>, span: Long, colors: List<Color>, picked: Long?, onPick: (Long) -> Unit) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val cursor = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()
    val end = System.currentTimeMillis()
    val start = end - span
    Canvas(
        Modifier.fillMaxWidth().height(170.dp).padding(top = 8.dp, bottom = 4.dp)
            .pointerInput(span) {
                // Left 32 dp hold the % labels
                fun time(x: Float) = start + ((x - 32.dp.toPx()) / (size.width - 32.dp.toPx())).coerceIn(0f, 1f).times(span).toLong()
                detectTapGestures { onPick(time(it.x)) }
            }
            .pointerInput(span) {
                fun time(x: Float) = start + ((x - 32.dp.toPx()) / (size.width - 32.dp.toPx())).coerceIn(0f, 1f).times(span).toLong()
                detectHorizontalDragGestures { change, _ -> onPick(time(change.position.x)) }
            }
            .semantics { contentDescription = chartDescription(samples) },
    ) {
        val left = 32.dp.toPx()
        val bottom = size.height - 16.dp.toPx() // time labels below
        val w = size.width - left
        fun x(t: Long) = left + (t - start).toFloat() / span * w
        fun y(p: Int) = bottom * (1 - p / 100f)
        for (p in listOf(0, 50, 100)) {
            drawLine(grid, Offset(left, y(p)), Offset(size.width, y(p)), 1.dp.toPx())
            val label = measurer.measure("$p %", labelStyle)
            drawText(label, topLeft = Offset(0f, (y(p) - label.size.height / 2).coerceIn(0f, bottom - label.size.height)))
        }
        // Time ticks: every 1/6/24 h, labelled with the clock time (or weekday for 7 days)
        val step = when { span <= 6 * HOUR -> HOUR; span <= 24 * HOUR -> 6 * HOUR; else -> 24 * HOUR }
        var tick = Instant.ofEpochMilli(start).atZone(zone).truncatedTo(if (step == 24 * HOUR) ChronoUnit.DAYS else ChronoUnit.HOURS)
        while (tick.toInstant().toEpochMilli() <= end) {
            val t = tick.toInstant().toEpochMilli()
            // 30 days: a tick per day, but only Mondays get a (date) label, else they overlap
            val month = span > 7 * 24 * HOUR
            if (t >= start && (step != 6 * HOUR || tick.hour % 6 == 0)) {
                drawLine(grid, Offset(x(t), bottom), Offset(x(t), bottom + 3.dp.toPx()), 1.dp.toPx())
                if (!month || tick.dayOfWeek == java.time.DayOfWeek.MONDAY) {
                    val label = measurer.measure(tick.format(if (month) date else if (step == 24 * HOUR) day else hm), labelStyle)
                    val lx = (x(t) - label.size.width / 2).coerceIn(left, size.width - label.size.width)
                    drawText(label, topLeft = Offset(lx, bottom + 3.dp.toPx()))
                }
            }
            tick = if (step == 24 * HOUR) tick.plusDays(1) else tick.plusHours(1)
        }
        // Charging: one band per charging phase (either bud). Per-reading slivers read as stray vertical lines, so
        // neighbouring intervals merge and every band is at least 4 dp wide
        val bands = ArrayList<LongArray>()
        for ((i, s) in samples.withIndex()) {
            if (s.left?.charging != true && s.right?.charging != true) continue
            val until = samples.getOrNull(i + 1)?.time ?: minOf(end, s.time + BatteryHistory.GAP_MS)
            if (until - s.time > BatteryHistory.GAP_MS) continue
            val last = bands.lastOrNull()
            if (last != null && s.time - last[1] <= MERGE_MS) last[1] = maxOf(last[1], until) else bands += longArrayOf(s.time, until)
        }
        // Drawn as a strip on the time axis, not full height: short phases otherwise look like stray vertical bars
        val minBand = 4.dp.toPx()
        val strip = 6.dp.toPx()
        for ((from, until) in bands.map { it[0] to it[1] }) {
            val bw = maxOf(x(until) - x(from), minBand)
            drawRoundRect(colors[0].copy(alpha = CHARGE_ALPHA), Offset(x(from), bottom - strip), Size(bw, strip), CornerRadius(strip / 2))
        }
        // Case first and quiet (thin, dashed), so the two buds stay on top and readable
        for (i in listOf(2, 0, 1)) {
            val pick = PICKS[i]
            val path = Path()
            var prev: BatterySample? = null
            for (s in samples) {
                // Older history may hold the 0 % glitch frame (see EarbudState 0x0303): not a real bud value
                val b = pick(s)?.takeIf { i == 2 || it.percent > 0 }
                if (b == null) { prev = null; continue }
                val old = prev
                // Values are only stored on change, so hold the old level until the new one (step line)
                if (old != null && s.time - old.time <= BatteryHistory.GAP_MS) {
                    path.lineTo(x(s.time), y(pick(old)!!.percent))
                    path.lineTo(x(s.time), y(b.percent))
                } else {
                    path.moveTo(x(s.time), y(b.percent))
                }
                prev = s
            }
            // Unchanged since the last stored value: hold it up to now (at most one gap)
            prev?.let { last -> path.lineTo(x(minOf(end, last.time + BatteryHistory.GAP_MS)), y(pick(last)!!.percent)) }
            val stroke = if (i == 2) {
                Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
            } else {
                Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            }
            drawPath(path, if (i == 2) colors[i].copy(alpha = 0.7f) else colors[i], style = stroke)
        }
        picked?.let { drawLine(cursor, Offset(x(it), 0f), Offset(x(it), bottom), 1.dp.toPx()) }
    }
}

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
