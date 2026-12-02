package app.airctl.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.airctl.Aging
import app.airctl.DischargeEntry
import app.airctl.airApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import app.airctl.R

/** Battery ageing (PRD Phase 4): full-charge runtime of the first vs the last month, only with enough data. */
@Composable
internal fun AgingCard(charging: Boolean) = SectionCard(stringResource(R.string.battery_aging_title)) {
    val log = LocalContext.current.airApp.dischargeLog
    val res = LocalResources.current
    // Reload when charging starts or stops, that is when a discharge gets logged
    val entries by produceState(emptyList<DischargeEntry>(), charging) { value = withContext(Dispatchers.IO) { log.load() } }
    val lines = listOf("L", "R").map { side ->
        val name = res.side(side)
        when (val r = Aging.evaluate(entries.filter { it.side == side })) {
            is Aging.TooLittle -> res.getString(
                R.string.battery_aging_too_little, name,
                res.getQuantityString(R.plurals.battery_discharges, r.count, r.count),
                res.getQuantityString(R.plurals.battery_days, r.days, r.days),
            )
            is Aging.Trend -> res.getString(
                R.string.battery_aging_trend, name, res.hoursNumber(r.firstHours), res.hoursNumber(r.lastHours),
                (if (r.changePercent > 0) "+" else "") + res.percent(r.changePercent),
                res.getQuantityString(R.plurals.battery_discharges, r.count, r.count),
                res.getQuantityString(R.plurals.battery_days, r.days, r.days),
            )
        }
    }
    for (line in lines) Text(line, style = MaterialTheme.typography.bodySmall)
    var info by remember { mutableStateOf(false) }
    InfoLabel(stringResource(R.string.battery_aging_how), info) { info = !info }
    HintText(stringResource(R.string.battery_aging_hint, Aging.MIN_DAYS, Aging.MIN_PER_MONTH), info)
}
