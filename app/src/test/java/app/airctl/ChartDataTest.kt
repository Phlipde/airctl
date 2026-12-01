package app.airctl

import app.airctl.protocol.Battery
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartDataTest {
    private val m = 60_000L
    private fun s(t: Long, l: Int?, r: Int? = null, lc: Boolean = false) =
        BatterySample(t * m, l?.let { Battery(it, lc) }, r?.let { Battery(it, false) }, null)

    @Test fun splitsAtGapsDropsGlitchAndHoldsLastValue() {
        // left: 0, 10 min; 0 % glitch at 15; 20 min; then a 60 min gap; 80 min
        val samples = listOf(s(0, 90), s(10, 88), s(15, 0), s(20, 86), s(80, 80))
        val lines = ChartData.lines(samples, origin = 0, end = 90 * m).filter { it.key.startsWith("L") }
        assertEquals(2, lines.size)
        assertEquals(listOf(90, 88, 86), lines[0].y) // glitch dropped, no hold before a gap
        assertEquals(listOf(80, 80), lines[1].y) // held until "now" (90 min)
        assertEquals(1.5, lines[1].x.last(), 1e-9)
        assertEquals(2, lines.map { it.key }.toSet().size) // keys unique for Vico
        // The glitch frame also reports the case as 0 %: dropped as well
        val withCase = listOf(BatterySample(0, Battery(90, false), null, Battery(80, false)), BatterySample(m, Battery(0, false), null, Battery(0, false)))
        assertEquals(listOf(80, 80), ChartData.lines(withCase, 0, 2 * m).single { it.key.startsWith("C") }.y)
    }

    @Test fun mergesNearbyChargingPhases() {
        val samples = listOf(s(0, 50, lc = true), s(1, 51, lc = true), s(5, 52), s(12, 53, lc = true), s(13, 54), s(100, 60, lc = true), s(101, 61))
        assertEquals(listOf(0L..13 * m, 100 * m..101 * m), ChartData.chargeBands(samples, end = 200 * m))
    }
}
