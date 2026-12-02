package app.airctl

import app.airctl.protocol.Battery
import java.io.File

/** One battery reading; null = value not known at that time. */
data class BatterySample(val time: Long, val left: Battery?, val right: Battery?, val case: Battery?) {
    fun encode() = listOf(left, right, case).joinToString(",", prefix = "$time,") { b -> b?.let { it.percent or if (it.charging) 0x80 else 0 }?.toString() ?: "" }

    companion object {
        fun decode(line: String): BatterySample? {
            val p = line.split(",")
            if (p.size != 4) return null
            val t = p[0].toLongOrNull() ?: return null
            fun b(s: String) = s.toIntOrNull()?.let(Battery::of)
            return BatterySample(t, b(p[1]), b(p[2]), b(p[3]))
        }
    }
}

/** Battery readings in a small CSV file in app storage; only changes are written, 30 days are kept. */
class BatteryHistory(private val file: File) {
    @Synchronized
    fun append(s: BatterySample) {
        if (s.left == null && s.right == null) return
        val last = load(0).lastOrNull()
        if (last != null && last.left == s.left && last.right == s.right && last.case == s.case) return
        file.appendText(s.encode() + "\n")
        if (file.length() > 256 * 1024) {
            val keep = load(s.time - KEEP_MS)
            file.writeText(keep.joinToString("") { it.encode() + "\n" })
        }
    }

    /** Merges readings from a backup: same time stamp counts once, sorted, the last 30 days kept. */
    @Synchronized
    fun import(samples: List<BatterySample>) {
        if (samples.isEmpty()) return
        val all = (load(0) + samples).distinctBy { it.time }.sortedBy { it.time }
        val keep = all.filter { it.time >= all.last().time - KEEP_MS }
        file.writeText(keep.joinToString("") { it.encode() + "\n" })
    }

    @Synchronized
    fun load(since: Long): List<BatterySample> =
        if (!file.exists()) emptyList() else file.readLines().mapNotNull(BatterySample::decode).filter { it.time >= since }

    companion object {
        const val KEEP_MS = 30L * 24 * 3600 * 1000
        /** Readings further apart than this are drawn as separate lines and not used for the drain rate. */
        const val GAP_MS = 45L * 60 * 1000

        /** Small rises inside a discharge are measurement noise (the buds report e.g. 41 → 42 → 37), not charging. */
        const val NOISE = 2

        /**
         * Latest uninterrupted discharge of one bud: [perHour] by least squares over the readings (each level at
         * the time it was reached), not just first and last. Ends at charging, a missing value or a gap.
         * Needs 30 min and 3 % drop, else null.
         */
        fun discharge(samples: List<BatterySample>, pick: (BatterySample) -> Battery?): Discharge? {
            val run = ArrayList<Pair<Long, Int>>() // newest first
            for (s in samples.asReversed()) {
                val b = pick(s) ?: break
                if (b.charging) break
                val newer = run.lastOrNull()
                if (newer != null && (newer.first - s.time > GAP_MS || b.percent < newer.second - NOISE)) break
                run += s.time to b.percent
            }
            // Keep each level once, at the time it was reached (other buds' changes repeat it)
            val pts = run.asReversed().filterIndexed { i, p -> i == 0 || p.second != run[run.size - i].second }.toMutableList()
            // Full: may have sat in the case for hours, so start at the first reading below 100
            if (pts.size > 1 && pts[0].second == 100) pts.removeAt(0)
            if (pts.size < 3) return null
            val t0 = pts.first().first
            val xs = pts.map { (it.first - t0) / 3_600_000.0 }
            val ys = pts.map { it.second.toDouble() }
            val hours = xs.last()
            if (hours < 0.5 || ys.first() - ys.last() < 3) return null
            val mx = xs.average(); val my = ys.average()
            val slope = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) } / xs.sumOf { (it - mx) * (it - mx) }
            // Standard error of the slope, at least the 1 % reading step over the observed span
            val ss = xs.indices.sumOf { val e = ys[it] - (my + slope * (xs[it] - mx)); e * e }
            val se = kotlin.math.sqrt(ss / (xs.size - 2) / xs.sumOf { (it - mx) * (it - mx) })
            val err = maxOf(se, 1.0 / hours)
            return if (slope < 0) Discharge(-slope, t0, pts.first().second, pts.last().first, pts.last().second, err) else null
        }

        /** The discharge before the latest charging: shown while the current one is still too short. */
        fun previousDischarge(samples: List<BatterySample>, pick: (BatterySample) -> Battery?): Discharge? {
            var j = samples.indexOfLast { pick(it)?.charging == true }
            if (j < 0) return null
            while (j > 0 && pick(samples[j - 1])?.charging == true) j--
            // The level often rises a moment before the charging flag (7 → 18 → 18 ⚡): that rise is charging too
            fun pct(i: Int) = pick(samples[i])?.percent ?: 0
            while (j > 1 && pct(j - 1) > pct(j - 2) + NOISE) j--
            return discharge(samples.subList(0, j), pick)
        }

        /** Every finished discharge in [samples] (each one ends where charging starts), oldest first. */
        fun discharges(samples: List<BatterySample>, pick: (BatterySample) -> Battery?): List<Discharge> =
            samples.indices
                .filter { i -> pick(samples[i])?.charging == true && (i == 0 || pick(samples[i - 1])?.charging != true) }
                .mapNotNull { j -> previousDischarge(samples.subList(0, j + 1), pick) }
                .distinctBy { it.since }

        fun drainPerHour(samples: List<BatterySample>, pick: (BatterySample) -> Battery?) = discharge(samples, pick)?.perHour

        /** Time of the newest reading where the bud was charging, null if none in [samples]. */
        fun lastCharged(samples: List<BatterySample>, pick: (BatterySample) -> Battery?) =
            samples.lastOrNull { pick(it)?.charging == true }?.time
    }
}

/** A discharge: [perHour] (± [perHourErr]) % per hour from [since] ([fromPercent]) to [until] ([toPercent]). */
data class Discharge(val perHour: Double, val since: Long, val fromPercent: Int, val until: Long, val toPercent: Int, val perHourErr: Double = 0.0) {
    /** Hours left at [percent] for the rate ± 2 errors; the upper end is null when the slow end is no drain at all. */
    fun remaining(percent: Int): Pair<Double, Double?> =
        percent / (perHour + 2 * perHourErr) to (perHour - 2 * perHourErr).takeIf { it > 0 }?.let { percent / it }
}
