package app.airctl.transport

import app.airctl.protocol.Gaia
import app.airctl.protocol.hex
import app.airctl.protocol.parseHex
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ReplayTransportTest {
    private val battery = "FF 03 00 03 03 4B 61 03 64 E4 28"
    private val anc = "FF 03 00 06 03 4B 31 20 01 00 00 64 64 05"

    @Test fun replaysRecordingAndMirrorsSets() = runBlocking {
        // Requests and errors in the recording are skipped; the later ANC response wins
        val t = ReplayTransport(listOf("FF 03 00 00 03 4B 30 20", "FF 03 00 06 03 4B 31 20 03 00 00 64 64 05", battery, anc, "FF 03 00 01 03 4B 61 8A 06"))
        t.connect()
        assertEquals(listOf(anc, battery), t.incoming.take(2).toList().map { it.hex() })

        t.send(Gaia.encode(0x0303, parseHex("6B 0D 7D B5")))
        assertEquals(battery, t.incoming.first().hex())
        // SET ANC Auto → empty ack, then GET 0x01A0 reads it back
        t.send(Gaia.encode(0x0120, parseHex("07 00 00 64 64")))
        assertEquals("FF 03 00 00 03 4B 21 20", t.incoming.first().hex())
        t.send(Gaia.encode(0x01A0, ByteArray(0)))
        assertEquals("FF 03 00 05 03 4B 31 20 07 00 00 64 64", t.incoming.first().hex())
        // Unknown command: empty ack
        t.send(Gaia.encode(0x0361, parseHex("01")))
        assertEquals("FF 03 00 00 03 4B 61 61", t.incoming.first().hex())
    }
}
