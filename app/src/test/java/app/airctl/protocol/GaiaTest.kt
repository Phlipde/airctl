package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Byte sequences taken from the Pixel 7a HCI capture of the official app (2026-11-29). */
class GaiaTest {
    @Test fun encodesBatteryRequestLikeOfficialApp() =
        assertEquals("FF 03 00 04 03 4B 60 03 6B 0C 99 FE", Gaia.encode(0x0303, parseHex("6B0C99FE")).hex())

    @Test fun encodesAncSet() =
        assertEquals("FF 03 00 05 03 4B 20 20 03 00 00 64 64", Gaia.encode(0x0120, parseHex("0300006464")).hex())

    @Test fun encodesGestureAndEqSet() {
        assertEquals("FF 03 00 03 03 4B 20 21 01 02 05", Gaia.encode(0x0121, parseHex("010205")).hex())
        assertEquals("FF 03 00 01 03 4B 20 04 09", Gaia.encode(0x0104, parseHex("09")).hex())
    }

    @Test fun parsesBatteryResponseSplitAcrossChunks() {
        val parser = FrameParser()
        assertTrue(parser.feed(parseHex("00 FF 03 00 03 03 4B")).isEmpty())
        val p = parser.feed(parseHex("61 03 64 64 32")).single()
        assertEquals(Gaia.Type.RESPONSE, p.type)
        assertEquals(0x0303, p.v2)
        assertEquals("Akku response: L 100 % · R 100 % · Case 50 %", Decoder.describe(p))
    }

    @Test fun parsesMergedFramesNotificationAndError() {
        val packets = FrameParser().feed(parseHex("FF 03 00 06 03 4B 70 F7 03 00 00 64 64 05  FF 03 00 01 03 4B 61 8A 06"))
        assertEquals(2, packets.size)
        assertEquals(Gaia.Type.NOTIFICATION, packets[0].type)
        assertEquals(0x03F7, packets[0].v2)
        assertEquals("ANC-Meldung notification: ANC, Stärke 100", Decoder.describe(packets[0]))
        assertEquals(Gaia.Type.ERROR, packets[1].type)
        assertEquals(0x030A, packets[1].v2)
    }

    @Test fun decodesGestureList() {
        val p = FrameParser().feed(parseHex("FF 03 00 0C 03 4B 31 21 01 02 02 01 03 14 02 02 06 02 03 06")).single()
        assertEquals("Gesten response: L2× Play/Pause · L3× Modus NC↔Sport · R2× Nächster · R3× Nächster", Decoder.describe(p))
    }

    @Test fun roundTripsEveryPreset() {
        for (c in Commands.read + Commands.write) {
            val p = FrameParser().feed(Gaia.encode(c.v2, c.payload())).single()
            assertEquals(c.label, c.v2, p.v2)
            assertTrue(c.label, !Gaia.isBlocked(c.v2))
        }
    }

    @Test fun blocksDangerousCommands() {
        for (v2 in listOf(0x0105, 0x0107, 0x0343, 0x0328)) assertTrue(Gaia.isBlocked(v2))
    }
}
