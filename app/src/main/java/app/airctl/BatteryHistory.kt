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

    @Synchronized
    fun load(since: Long): List<BatterySample> =
        if (!file.exists()) emptyList() else file.readLines().mapNotNull(BatterySample::decode).filter { it.time >= since }

    companion object {
        const val KEEP_MS = 30L * 24 * 3600 * 1000
        /** Readings further apart than this are drawn as separate lines and not used for the drain rate. */
        const val GAP_MS = 45L * 60 * 1000

        /**
         * Drain in %/h over the latest uninterrupted discharge of one bud (not charging, no gap, falling or flat).
         * Needs at least 30 minutes and 2 % drop, else null.
         */
        fun drainPerHour(samples: List<BatterySample>, pick: (BatterySample) -> Battery?): Double? {
            val run = ArrayList<Pair<Long, Int>>()
            for (s in samples.asReversed()) {
                val b = pick(s) ?: break
                if (b.charging) break
                val newer = run.lastOrNull()
                if (newer != null && (newer.first - s.time > GAP_MS || b.percent < newer.second)) break
                run += s.time to b.percent
            }
            if (run.size < 2) return null
            val hours = (run.first().first - run.last().first) / 3_600_000.0
            val drop = run.last().second - run.first().second
            return if (hours >= 0.5 && drop >= 2) drop / hours else null
        }
    }
}
