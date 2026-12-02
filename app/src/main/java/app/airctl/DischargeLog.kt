package app.airctl

import java.io.File
import kotlin.math.roundToInt

/** One finished discharge, kept without time limit (the raw history only keeps 30 days). */
data class DischargeEntry(val since: Long, val side: String, val perHour: Double, val hours: Double) {
    /** Runtime for a full charge at this rate. */
    val fullHours get() = 100 / perHour
    fun encode() = "$since,$side,${"%.3f".format(java.util.Locale.ROOT, perHour)},${"%.2f".format(java.util.Locale.ROOT, hours)}"

    companion object {
        fun decode(line: String) = line.split(",").takeIf { it.size == 4 }?.let { p ->
            val since = p[0].toLongOrNull(); val rate = p[2].toDoubleOrNull(); val h = p[3].toDoubleOrNull()
            if (since == null || rate == null || h == null) null else DischargeEntry(since, p[1], rate, h)
        }
    }
}

/** Long-term discharge summaries for the battery ageing view (PRD Phase 4). */
class DischargeLog(private val file: File) {
    fun load(): List<DischargeEntry> =
        if (!file.exists()) emptyList() else file.readLines().mapNotNull(DischargeEntry::decode).sortedBy { it.since }

    /** Adds discharges not yet logged (same side and start); safe to call with overlapping history. */
    @Synchronized fun merge(side: String, found: List<Discharge>) {
        val known = load().filter { it.side == side }.map { it.since }.toSet()
        val new = found.filter { it.since !in known }
            .map { DischargeEntry(it.since, side, it.perHour, (it.until - it.since) / 3_600_000.0) }
        if (new.isNotEmpty()) file.appendText(new.joinToString("") { it.encode() + "\n" })
    }

    /** Adds entries from a backup that are not logged yet (same side and start). */
    @Synchronized fun import(entries: List<DischargeEntry>) {
        val known = load().map { it.side to it.since }.toSet()
        val new = entries.filter { (it.side to it.since) !in known }.distinctBy { it.side to it.since }
        if (new.isNotEmpty()) file.appendText(new.joinToString("") { it.encode() + "\n" })
    }
}

/** Ageing trend: average full-charge runtime of the first vs the last month, only with enough data. */
object Aging {
    const val MIN_DAYS = 60
    const val MIN_PER_MONTH = 5
    private const val MONTH = 30L * 24 * 3_600_000

    sealed interface Result
    data class TooLittle(val count: Int, val days: Int) : Result
    data class Trend(val firstHours: Double, val lastHours: Double, val count: Int, val days: Int) : Result {
        val changePercent get() = ((lastHours / firstHours - 1) * 100).roundToInt()
    }

    fun evaluate(entries: List<DischargeEntry>): Result {
        // Short discharges (< 1 h) say little about capacity; their rate is dominated by noise
        val use = entries.filter { it.hours >= 1.0 }
        val days = if (use.isEmpty()) 0 else ((use.last().since - use.first().since) / (24 * 3_600_000L)).toInt()
        if (days < MIN_DAYS) return TooLittle(use.size, days)
        val first = use.filter { it.since < use.first().since + MONTH }
        val last = use.filter { it.since > use.last().since - MONTH }
        if (first.size < MIN_PER_MONTH || last.size < MIN_PER_MONTH) return TooLittle(use.size, days)
        return Trend(first.map { it.fullHours }.average(), last.map { it.fullHours }.average(), use.size, days)
    }
}
