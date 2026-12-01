package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Test

class LowBatteryTest {
    private fun b(p: Int, c: Boolean = false) = Battery(p, c)

    @Test fun warnsOncePerDischarge() {
        var warned = emptySet<String>()
        fun step(l: Battery?, r: Battery?): List<String> = LowBattery.check(l, r, warned).also { warned = it.second }.first
        assertEquals(emptyList<String>(), step(b(16), b(40)))
        assertEquals(listOf("Links"), step(b(15), b(40)))
        assertEquals(emptyList<String>(), step(b(14), b(40)))   // already warned
        assertEquals(emptyList<String>(), step(b(17), b(40)))   // ±2 % noise does not re-arm
        assertEquals(emptyList<String>(), step(b(14), b(40)))
        assertEquals(emptyList<String>(), step(b(14, true), b(12, true))) // charging: no warning, re-armed
        assertEquals(listOf("Links", "Rechts"), step(b(10), b(12)))
        assertEquals(emptyList<String>(), step(null, null))     // disconnected keeps the state
        assertEquals(setOf("Links", "Rechts"), warned)
    }
}
