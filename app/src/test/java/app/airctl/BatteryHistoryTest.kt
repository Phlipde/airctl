package app.airctl

import app.airctl.protocol.Battery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class BatteryHistoryTest {
    private val h = 3_600_000L
    private fun s(t: Long, l: Int?, r: Int? = l, lc: Boolean = false) =
        BatterySample(t, l?.let { Battery(it, lc) }, r?.let { Battery(it, false) }, Battery(50, false))

    @Test fun encodeDecode() {
        val x = BatterySample(123, Battery(90, true), null, Battery(50, false))
        assertEquals("123,218,,50", x.encode())
        assertEquals(x, BatterySample.decode(x.encode()))
        assertNull(BatterySample.decode("garbage"))
    }

    @Test fun drainOverLatestDischarge() {
        // charged to 100 at t=0, then 100 -> 90 over 2 h (gaps < 45 min)
        val list = listOf(s(0, 80, lc = true), s(h / 10, 100), s(h / 2, 97), s(h, 95), s(3 * h / 2, 92), s(2 * h, 90))
        assertEquals(10 / 1.9, BatteryHistory.drainPerHour(list) { it.left }!!, 0.01) // run starts at 100 % (t = 0.1 h)
    }

    @Test fun drainStopsAtGapAndChargingAndNeedsData() {
        val gap = listOf(s(0, 100), s(h, 90), s(3 * h, 89), s(3 * h + h / 2, 88))
        assertNull(BatteryHistory.drainPerHour(gap) { it.left }) // only 30 min / 1 % after the gap
        assertNull(BatteryHistory.drainPerHour(listOf(s(0, 90, lc = true), s(h, 95, lc = true))) { it.left })
    }

    @Test fun appendSkipsUnchanged() {
        val f = File.createTempFile("battery", ".csv").apply { deleteOnExit(); writeText("") }
        val hist = BatteryHistory(f)
        hist.append(s(1, 90))
        hist.append(s(2, 90))
        hist.append(s(3, 89))
        hist.append(BatterySample(4, null, null, Battery(40, false)))
        assertEquals(listOf(1L, 3L), hist.load(0).map { it.time })
    }
}
