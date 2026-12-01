package app.airctl.protocol

/** One warning per bud and discharge when it drops to [LOW] %; re-armed by charging or rising above [LOW] + [REARM]. */
object LowBattery {
    const val LOW = 15
    private const val REARM = 5

    /** Sides ("Links"/"Rechts") to warn about now, and the new set of already warned sides. */
    fun check(left: Battery?, right: Battery?, warned: Set<String>): Pair<List<String>, Set<String>> {
        val now = mutableListOf<String>()
        val next = warned.toMutableSet()
        for ((side, b) in listOf("Links" to left, "Rechts" to right)) {
            when {
                b == null -> Unit
                b.charging || b.percent > LOW + REARM -> next -= side
                b.percent <= LOW && side !in warned -> { now += side; next += side }
            }
        }
        return now to next
    }
}
