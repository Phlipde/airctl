package app.airctl.protocol

/** When a rule runs: right after connecting, or once per discharge when the lower bud reaches [percent]. */
sealed interface Trigger {
    data object OnConnect : Trigger
    data class BatteryAtMost(val percent: Int) : Trigger
}

/** What a rule does: only settings with a confirmed SET. Strength 0 in ANC is the "0 %" mode. */
sealed interface RuleAction {
    data class SetAnc(val mode: Int, val level: Int) : RuleAction
    data class SetEq(val preset: Int) : RuleAction
}

/** Automatic profile with a visible trigger (PRD Phase 4: transparent triggers, no hidden automation). */
data class AutoRule(val trigger: Trigger, val action: RuleAction) {
    val label: String get() {
        val t = when (trigger) {
            Trigger.OnConnect -> "Beim Verbinden"
            is Trigger.BatteryAtMost -> "Akku ≤ ${trigger.percent} %"
        }
        val a = when (action) {
            is RuleAction.SetAnc -> Anc(action.mode, action.level).label
            is RuleAction.SetEq -> "Klang ${Codes.eqPresets[action.preset] ?: "0x%02X".format(action.preset)}"
        }
        return "$t → $a"
    }

    fun encode(): String {
        val t = when (trigger) { Trigger.OnConnect -> "connect"; is Trigger.BatteryAtMost -> "battery:${trigger.percent}" }
        val a = when (action) { is RuleAction.SetAnc -> "anc:${action.mode}:${action.level}"; is RuleAction.SetEq -> "eq:${action.preset}" }
        return "$t|$a"
    }

    companion object {
        private const val REARM = 5

        fun decode(line: String): AutoRule? {
            val (t, a) = line.split("|").takeIf { it.size == 2 } ?: return null
            val tp = t.split(":"); val ap = a.split(":").map { it.toIntOrNull() }
            val trigger = when {
                tp[0] == "connect" -> Trigger.OnConnect
                tp[0] == "battery" && tp.size == 2 -> tp[1].toIntOrNull()?.let { Trigger.BatteryAtMost(it.coerceIn(1, 99)) }
                else -> null
            } ?: return null
            val action = when {
                a.startsWith("anc:") && ap.size == 3 && ap[1] != null && ap[2] != null -> RuleAction.SetAnc(ap[1]!!, ap[2]!!.coerceIn(0, 100))
                a.startsWith("eq:") && ap.size == 2 && ap[1] != null -> RuleAction.SetEq(ap[1]!!)
                else -> null
            } ?: return null
            return AutoRule(trigger, action)
        }

        fun encodeAll(rules: List<AutoRule>) = rules.joinToString("\n") { it.encode() }
        fun decodeAll(text: String?) = text.orEmpty().lines().mapNotNull(::decode)

        /**
         * Rules to run now and the new set of fired battery rules (by index). Connect rules run when [justConnected];
         * a battery rule fires once when the lower non-charging bud is at or below its value and re-arms on charging
         * or when that bud is [REARM] % above it.
         */
        fun due(rules: List<AutoRule>, justConnected: Boolean, left: Battery?, right: Battery?, fired: Set<Int>): Pair<List<AutoRule>, Set<Int>> {
            val now = mutableListOf<AutoRule>()
            val next = fired.toMutableSet()
            val buds = listOfNotNull(left, right)
            val lowest = buds.filter { !it.charging }.minOfOrNull { it.percent }
            for ((i, r) in rules.withIndex()) {
                when (val t = r.trigger) {
                    Trigger.OnConnect -> if (justConnected) now += r
                    is Trigger.BatteryAtMost -> when {
                        buds.isEmpty() -> Unit
                        lowest == null || lowest > t.percent + REARM -> next -= i
                        lowest <= t.percent && i !in fired -> { now += r; next += i }
                    }
                }
            }
            return now to next
        }
    }
}
