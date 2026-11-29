package app.airctl.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.airctl.BatteryHistory
import app.airctl.BatterySample
import app.airctl.UiState
import app.airctl.airApp
import app.airctl.protocol.Battery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val RANGES = listOf("24 h" to 24L * 3600_000, "7 Tage" to 7L * 24 * 3600_000)

/** Battery history chart, drain rate / remaining time, and the battery-saving query switch. */
@Composable
internal fun BatteryStatsCard(state: UiState, onSaverChange: (Boolean) -> Unit) = SectionCard("Akku-Verlauf") {
    val history = LocalContext.current.airApp.batteryHistory
    var range by remember { mutableIntStateOf(0) }
    var samples by remember { mutableStateOf(emptyList<BatterySample>()) }
    val e = state.earbuds
    val span = RANGES[range].second
    // Reload whenever a new value arrived (the app writes it to the history at the same time)
    LaunchedEffect(range, e.left, e.right, e.case) {
        samples = withContext(Dispatchers.IO) { history.load(System.currentTimeMillis() - span) }
    }
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.outline)

    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        RANGES.forEachIndexed { i, (label, _) ->
            SegmentedButton(selected = range == i, onClick = { range = i }, shape = SegmentedButtonDefaults.itemShape(i, RANGES.size), icon = {}) {
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    if (samples.size < 2) {
        Text(
            "Noch zu wenig Daten. Der Verlauf füllt sich, solange die App mit den Earbuds verbunden ist " +
                "(mit „Hintergrund“ auch bei geschlossener App).",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 12.dp),
        )
    } else {
        Chart(samples, span, colors)
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf("Links", "Rechts", "Case").forEachIndexed { i, name ->
                Box(Modifier.size(8.dp).background(colors[i], CircleShape))
                Text(name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp, end = 12.dp))
            }
        }
        Text(summary(samples, e.left, e.right), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
        Text(
            "Akkuschonend abfragen. An: nur die Werte, die die Earbuds bei jeder Änderung selbst melden. " +
                "Aus: zusätzlich jede Minute nachfragen (dichterer Verlauf, etwas mehr Verbrauch).",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Switch(checked = state.batterySaver, onCheckedChange = onSaverChange)
    }
}

@Composable
private fun Chart(samples: List<BatterySample>, span: Long, colors: List<Color>) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val picks = listOf<(BatterySample) -> Battery?>({ it.left }, { it.right }, { it.case })
    val end = System.currentTimeMillis()
    val start = end - span
    Canvas(
        Modifier.fillMaxWidth().height(140.dp).padding(vertical = 12.dp)
            .semantics { contentDescription = "Akku-Verlauf, ${samples.size} Messwerte" },
    ) {
        fun x(t: Long) = (t - start).toFloat() / span * size.width
        fun y(p: Int) = size.height * (1 - p / 100f)
        for (p in listOf(0, 50, 100)) drawLine(grid, Offset(0f, y(p)), Offset(size.width, y(p)), 1.dp.toPx())
        picks.forEachIndexed { i, pick ->
            val path = Path()
            var prev: BatterySample? = null
            for (s in samples) {
                val b = pick(s)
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
            drawPath(path, colors[i], style = Stroke(width = 2.dp.toPx()))
        }
    }
}

private fun summary(samples: List<BatterySample>, left: Battery?, right: Battery?): String {
    val rates = listOf("L" to (BatteryHistory.drainPerHour(samples) { it.left } to left), "R" to (BatteryHistory.drainPerHour(samples) { it.right } to right))
        .filter { it.second.first != null }
    if (rates.isEmpty()) return "Verbrauch: noch keine Entladephase von mindestens 30 Minuten aufgezeichnet."
    val drain = rates.joinToString(" · ") { (side, r) -> "$side ${"%.1f".format(r.first)} %/h" }
    // Remaining time: the bud that runs out first
    val left_ = rates.mapNotNull { (_, r) -> r.second?.takeIf { !it.charging }?.let { b -> b.percent / r.first!! } }.minOrNull()
    return "Verbrauch zuletzt: $drain" + (left_?.let { " · reicht noch ca. ${it.roundToInt()} h" } ?: "")
}
