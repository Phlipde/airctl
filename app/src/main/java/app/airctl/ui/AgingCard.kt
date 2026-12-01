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
import java.util.Locale

/** Battery ageing (PRD Phase 4): full-charge runtime of the first vs the last month, only with enough data. */
@Composable
internal fun AgingCard(charging: Boolean) = SectionCard("Akku-Alterung") {
    val log = LocalContext.current.airApp.dischargeLog
    // Reload when charging starts or stops, that is when a discharge gets logged
    val entries by produceState(emptyList<DischargeEntry>(), charging) { value = withContext(Dispatchers.IO) { log.load() } }
    val lines = listOf("Links" to "L", "Rechts" to "R").map { (name, side) ->
        when (val r = Aging.evaluate(entries.filter { it.side == side })) {
            is Aging.TooLittle -> "$name: ${r.count} Entladung(en) über ${r.days} Tage – noch zu wenig"
            is Aging.Trend -> "$name: volle Ladung erster Monat ca. ${h(r.firstHours)}, letzter Monat ca. ${h(r.lastHours)} " +
                "(${if (r.changePercent > 0) "+" else ""}${r.changePercent} %, ${r.count} Entladungen über ${r.days} Tage)"
        }
    }
    for (line in lines) Text(line, style = MaterialTheme.typography.bodySmall)
    var info by remember { mutableStateOf(false) }
    InfoLabel("Wie wird das berechnet?", info) { info = !info }
    HintText(
        "Vergleicht, wie lange eine volle Ladung reicht. Aussagekräftig erst ab ${Aging.MIN_DAYS} Tagen mit je " +
            "${Aging.MIN_PER_MONTH} Entladungen von mindestens 1 h im ersten und letzten Monat. ANC, Lautstärke und " +
            "Temperatur beeinflussen den Verbrauch stärker als die Alterung – kleine Änderungen sind kein Befund.",
        info,
    )
}

private fun h(x: Double) = "${"%.1f".format(Locale.GERMAN, x)} h"
