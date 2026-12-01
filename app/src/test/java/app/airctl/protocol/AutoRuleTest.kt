package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoRuleTest {
    private val connect = AutoRule(Trigger.OnConnect, RuleAction.SetAnc(Codes.ANC_TRANSPARENT, 100))
    private val low = AutoRule(Trigger.BatteryAtMost(20), RuleAction.SetAnc(Codes.ANC_ON, 0))

    @Test fun encodeDecodeAndLabel() {
        val eq = AutoRule(Trigger.BatteryAtMost(30), RuleAction.SetEq(0x09))
        assertEquals(listOf(connect, low, eq), AutoRule.decodeAll(AutoRule.encodeAll(listOf(connect, low, eq))))
        assertNull(AutoRule.decode("connect|volume:3"))
        assertNull(AutoRule.decode("garbage"))
        assertEquals("Beim Verbinden → Transparenz", connect.label)
        assertEquals("Akku ≤ 20 % → 0 %", low.label)
    }

    @Test fun connectRulesRunOnceBatteryRulesOncePerDischarge() {
        val rules = listOf(connect, low)
        var fired = emptySet<Int>()
        fun step(conn: Boolean, l: Int?, r: Int?, charging: Boolean = false): List<AutoRule> =
            AutoRule.due(rules, conn, l?.let { Battery(it, charging) }, r?.let { Battery(it, charging) }, fired).also { fired = it.second }.first
        assertEquals(listOf(connect), step(true, 80, 90))
        assertEquals(emptyList<AutoRule>(), step(false, 21, 90))
        assertEquals(listOf(low), step(false, 20, 90))      // lower bud decides
        assertEquals(emptyList<AutoRule>(), step(false, 18, 22))
        assertEquals(emptyList<AutoRule>(), step(false, 22, 40)) // noise does not re-arm
        assertEquals(emptyList<AutoRule>(), step(false, 30, 40, charging = true)) // charging re-arms
        assertEquals(listOf(low), step(false, 19, 40))
        assertEquals(emptyList<AutoRule>(), step(false, null, null)) // no values: state kept
        assertEquals(setOf(1), fired)
    }
}
