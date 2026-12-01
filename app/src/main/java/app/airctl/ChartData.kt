package app.airctl

import app.airctl.protocol.Battery

/** One unbroken line of the battery chart: [key] starts with the component ("L", "R", "C"), x in hours from the origin. */
data class ChartLine(val key: String, val x: List<Double>, val y: List<Int>)

/** Battery chart data without Android or Vico, so it can be tested. */
object ChartData {
    private const val HOUR = 3_600_000.0
    /** Charging intervals closer than this become one band. */
    const val MERGE_MS = 10L * 60 * 1000

    private val picks = listOf<Pair<String, (BatterySample) -> Battery?>>("L" to { it.left }, "R" to { it.right }, "C" to { it.case })

    /**
     * Lines per component, split at a missing value or a gap > [BatteryHistory.GAP_MS] (Vico has no gaps in a series).
     * A sample with a 0 % bud is the earbuds' glitch frame and dropped (its case value too). The last value is held up to [end], at most one gap.
     */
    fun lines(samples: List<BatterySample>, origin: Long, end: Long): List<ChartLine> {
        val out = ArrayList<ChartLine>()
        for ((name, pick) in picks) {
            var xs = ArrayList<Double>(); var ys = ArrayList<Int>()
            var last = -1L
            fun flush(holdUntil: Long?) {
                if (xs.isEmpty()) return
                if (holdUntil != null && holdUntil > last) { xs += (holdUntil - origin) / HOUR; ys += ys.last() }
                out += ChartLine("$name${out.size}", xs, ys)
                xs = ArrayList(); ys = ArrayList()
            }
            for (s in samples) {
                val b = pick(s)
                // Glitch frame (a bud at 0 %, see EarbudState 0x0303): skip it for all three, the lines go on
                if (s.left?.percent == 0 || s.right?.percent == 0) continue
                if (b == null || (last >= 0 && s.time - last > BatteryHistory.GAP_MS)) flush(null)
                if (b == null) { last = -1; continue }
                xs += (s.time - origin) / HOUR; ys += b.percent
                last = s.time
            }
            flush(minOf(end, last + BatteryHistory.GAP_MS))
        }
        return out
    }

    /** Charging phases (either bud) as millisecond ranges; neighbours closer than [MERGE_MS] merge. */
    fun chargeBands(samples: List<BatterySample>, end: Long): List<LongRange> {
        val bands = ArrayList<LongArray>()
        for ((i, s) in samples.withIndex()) {
            if (s.left?.charging != true && s.right?.charging != true) continue
            val until = samples.getOrNull(i + 1)?.time ?: minOf(end, s.time + BatteryHistory.GAP_MS)
            if (until - s.time > BatteryHistory.GAP_MS) continue
            val last = bands.lastOrNull()
            if (last != null && s.time - last[1] <= MERGE_MS) last[1] = maxOf(last[1], until) else bands += longArrayOf(s.time, until)
        }
        return bands.map { it[0]..it[1] }
    }
}
