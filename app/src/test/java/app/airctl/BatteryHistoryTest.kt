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

    @Test fun importMergesWithoutDuplicates() {
        val f = File.createTempFile("battery", ".csv").apply { delete() }
        val hist = BatteryHistory(f)
        hist.append(s(2 * h, 90))
        hist.import(listOf(s(h, 95), s(2 * h, 90), s(-40 * 24 * h, 99))) // same time once, older than 30 days dropped
        assertEquals(listOf(h, 2 * h), hist.load(Long.MIN_VALUE).map { it.time })
        f.delete()
    }

    @Test fun drainOverLatestDischarge() {
        // charged to 100 at t=0, then 100 -> 90 over 2 h (gaps < 45 min)
        val list = listOf(s(0, 80, lc = true), s(h / 10, 100), s(h / 2, 97), s(h, 95), s(3 * h / 2, 92), s(2 * h, 90))
        // Full plateau skipped: 97, 95, 92, 90 at 0.5 … 2 h → least squares 4.8 %/h
        val d = BatteryHistory.discharge(list) { it.left }!!
        assertEquals(4.8, d.perHour, 0.01)
        assertEquals(h / 2, d.since)
        assertEquals(97, d.fromPercent)
        // Fit error 0.28 %/h is below the 1 %-step floor over 1.5 h (0.67 %/h): 90 % lasts 14.7–26 h
        assertEquals(1 / 1.5, d.perHourErr, 0.001)
        val (lo, hi) = d.remaining(90)
        assertEquals(14.67, lo, 0.01)
        assertEquals(25.96, hi!!, 0.01)
        assertNull(d.copy(perHourErr = 3.0).remaining(90).second) // slow end would be no drain: open range
        assertEquals(0L, BatteryHistory.lastCharged(list) { it.left }) // last reading with the charging flag
    }

    @Test fun drainToleratesNoiseAndRepeats() {
        // 80 → 81 is noise (no break); 75 repeated because the other bud changed counts once
        val list = listOf(s(0, 80), s(h / 2, 81), s(h, 75, 99), s(3 * h / 2, 75, 98), s(2 * h, 70))
        val d = BatteryHistory.discharge(list) { it.left }!!
        assertEquals(0L, d.since)
        assertEquals(5.6, d.perHour, 0.2)
        // Recharged a moment ago: the run before the charging is still reported
        // (S25 log: the level rose one second before the charging flag came)
        val again = list + listOf(s(2 * h + h / 10, 76), s(2 * h + h / 10 + 1000, 76, lc = true), s(2 * h + h / 5, 79))
        assertNull(BatteryHistory.discharge(again) { it.left })
        assertEquals(d, BatteryHistory.previousDischarge(again) { it.left })
        // A rise of more than 2 % means it was charged in between: only the part after counts
        assertNull(BatteryHistory.discharge(listOf(s(0, 60), s(h, 50), s(2 * h, 70), s(3 * h, 69))) { it.left })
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
