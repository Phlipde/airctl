package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaseReadingTest {
    private fun state(vararg frames: String) = frames.fold(EarbudState()) { s, f -> s.apply(FrameParser().feed(parseHex(f)).single()) }

    @Test fun caseIsLiveOnlyWithABudInside() {
        // S25 read test: left in case, right in ear → live; both in ear → stale copy
        assertTrue(state("FF 03 00 06 03 4B 61 04 80 12 00 01 22 08").caseLive)
        assertFalse(state("FF 03 00 06 03 4B 61 04 80 20 08 01 20 00").caseLive)
        assertFalse(EarbudState().caseLive)
    }

    @Test fun lidFramesCarryTheCaseValue() {
        // 0x030A `5A 01` = 90 %, open; 0x03D4 `28 00` = 40 %, closed
        val s = state("FF 03 00 02 03 4B 61 0A 5A 01")
        assertEquals(Battery(90, false), s.case)
        assertEquals(true, s.caseOpen)
        val t = s.apply(FrameParser().feed(parseHex("FF 03 00 02 03 4B 70 D4 28 00")).single())
        assertEquals(Battery(40, false), t.case)
        assertEquals(false, t.caseOpen)
    }

    @Test fun encodeDecodeAndAge() {
        val r = CaseReading(Battery(90, true), 1_000L)
        assertEquals(r, CaseReading.decode(r.encode()))
        assertNull(CaseReading.decode("x"))
        assertNull(CaseReading.decode(null))
        val h = 3_600_000L
        assertEquals(AgeUnit.Now to 0L, age(0, 30_000))
        assertEquals(AgeUnit.Minutes to 5L, age(0, 5 * 60_000L))
        assertEquals(AgeUnit.Hours to 2L, age(0, 2 * h))
        assertEquals(AgeUnit.Days to 3L, age(0, 72 * h))
    }
}
