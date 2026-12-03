package app.airctl

import app.airctl.protocol.BudStatus
import app.airctl.protocol.EarbudState
import app.airctl.protocol.ToneBuffer
import app.airctl.transport.LinkState
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneBufferTest {
    private fun channel(pcm: ShortArray, n: Int) = pcm.filterIndexed { i, _ -> i % 2 == n }.map { abs(it.toInt()) }

    @Test fun onlyTheChosenChannelSounds() {
        for (left in listOf(true, false)) {
            val pcm = ToneBuffer.period(left)
            assertTrue(channel(pcm, if (left) 1 else 0).all { it == 0 })
            assertTrue(channel(pcm, if (left) 0 else 1).any { it > 20_000 })
        }
    }

    @Test fun beepThenPauseWithoutClicksOrClipping() {
        val s = channel(ToneBuffer.period(true), 0)
        assertEquals(14_400, s.size) // 300 ms
        val (beep, pause) = s.chunked(7_200)
        assertTrue(beep.chunked(480).all { it.max() > 10_000 }) // sounds the whole 150 ms
        assertTrue(pause.all { it == 0 })
        assertTrue(beep.first() == 0 && beep.take(5).max() < 1_000 && beep.takeLast(5).max() < 1_000)
        assertTrue(s.max() < Short.MAX_VALUE)
    }

    @Test fun blockedUnlessBothEarbudsAreKnownToBeOut() {
        val out = BudStatus(0)
        val inEar = BudStatus(0x2000)
        fun blocked(l: BudStatus?, r: BudStatus?, link: LinkState = LinkState.Connected, wear: Boolean? = true) =
            toneBlocked(UiState(link = link, earbuds = EarbudState(leftStatus = l, rightStatus = r, wearDetect = wear)), left = true)
        assertNull(blocked(out, out))
        assertNull(blocked(out, BudStatus(0x1000))) // the other one in the case
        assertNotNull(blocked(inEar, out))
        assertNotNull(blocked(out, inEar))
        assertNotNull(blocked(null, out))
        assertNotNull(blocked(out, null))
        assertNotNull(blocked(BudStatus(0x1000), out))
        assertNotNull(blocked(out, out, LinkState.Disconnected))
        assertNotNull(blocked(out, out, wear = false))
    }
}
