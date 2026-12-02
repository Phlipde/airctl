package app.airctl

import app.airctl.protocol.Battery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DischargeLogTest {
    private val h = 3_600_000L
    private val day = 24 * h

    @Test fun importSkipsKnownEntries() {
        val f = File.createTempFile("discharges", ".csv").apply { delete() }
        val log = DischargeLog(f)
        val a = DischargeEntry(0, "L", 10.0, 2.0)
        val b = DischargeEntry(0, "R", 12.0, 2.0)
        log.import(listOf(a))
        log.import(listOf(a, b, b))
        assertEquals(listOf("L", "R"), log.load().map { it.side })
        f.delete()
    }

    @Test fun findsEveryDischargeAndLogsEachOnce() {
        fun s(t: Long, p: Int, c: Boolean = false) = BatterySample(t, Battery(p, c), null, null)
        // Two discharges (100 → 80 over 2 h), each followed by charging
        val one = listOf(s(0, 100), s(h / 2, 95), s(h, 90), s(3 * h / 2, 85), s(2 * h, 80), s(2 * h + 60_000, 82, true))
        val two = one.map { it.copy(time = it.time + day) }
        val found = BatteryHistory.discharges(one + two) { it.left }
        assertEquals(2, found.size)
        assertEquals(10.0, found[0].perHour, 0.01)

        val f = File.createTempFile("discharges", ".csv").apply { delete() }
        val log = DischargeLog(f)
        log.merge("L", found)
        log.merge("L", found) // overlapping history: no duplicates
        log.merge("R", found.take(1))
        assertEquals(3, log.load().size)
        assertEquals(DischargeEntry(found[0].since, "L", 10.0, 1.5), log.load().first { it.side == "L" })
        f.delete()
    }

    @Test fun agingNeedsTwoMonthsAndEnoughDischarges() {
        fun e(d: Int, full: Double) = DischargeEntry(d * day, "L", 100 / full, 2.0)
        assertEquals(Aging.TooLittle(3, 20), Aging.evaluate(listOf(e(0, 5.0), e(10, 5.0), e(20, 5.0))))
        val months = (0 until 6).map { e(it, 5.0) } + (60 until 66).map { e(it, 4.5) } + listOf(DischargeEntry(30 * day, "L", 50.0, 0.5))
        val t = Aging.evaluate(months) as Aging.Trend
        assertEquals(5.0, t.firstHours, 0.001)
        assertEquals(4.5, t.lastHours, 0.001)
        assertEquals(-10, t.changePercent)
        assertTrue(t.count == 12) // the 0.5 h discharge is ignored
    }
}
