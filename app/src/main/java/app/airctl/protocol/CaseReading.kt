package app.airctl.protocol

/**
 * Last case battery value that was live, with its time. The earbuds keep reporting the old case value
 * while both are out of the case (S25, 2026-11-30), so only readings taken with a bud inside count.
 */
data class CaseReading(val battery: Battery, val at: Long) {
    fun encode() = "${battery.percent or if (battery.charging) 0x80 else 0},$at"

    companion object {
        fun decode(s: String?): CaseReading? = s?.split(",")?.takeIf { it.size == 2 }?.let { (v, t) ->
            val raw = v.toIntOrNull() ?: return null
            CaseReading(Battery.of(raw), t.toLongOrNull() ?: return null)
        }

        /** Frames that carry the case value: battery 0x0303, case/lid 0x030A and 0x03D4. */
        fun isCaseFrame(v2: Int) = v2 == 0x0303 || v2 == 0x030A || v2 == 0x03D4
    }
}

enum class AgeUnit { Now, Minutes, Hours, Days }

/** Age as unit and count (just now / 5 min / 2 h / 3 days); the UI turns it into text. */
fun age(at: Long, now: Long): Pair<AgeUnit, Long> {
    val min = (now - at).coerceAtLeast(0) / 60_000
    return when {
        min < 1 -> AgeUnit.Now to 0L
        min < 60 -> AgeUnit.Minutes to min
        min < 48 * 60 -> AgeUnit.Hours to min / 60
        else -> AgeUnit.Days to min / (24 * 60)
    }
}
