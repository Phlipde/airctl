package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsTest {
    @Test fun masksMacs() {
        assertEquals("Gerät …:EE:FF verbunden", Diagnostics.maskMacs("Gerät AA:BB:CC:DD:EE:FF verbunden"))
        // Hex frames with spaces stay readable
        assertEquals("FF 03 00 01 03 4B 31 26 01", Diagnostics.maskMacs("FF 03 00 01 03 4B 31 26 01"))
        // Device list / serial frames carry names and MACs in hex: payload and decoded text are hidden
        assertEquals(
            "12:00 < FF 03 00 3A 03 4B 61 44 … (ausgeblendet)",
            Diagnostics.maskMacs("12:00 < FF 03 00 3A 03 4B 61 44 00 17 53 32 35 | Phone AA:BB:CC:DD:EE:FF"),
        )
        assertEquals("> FF 03 00 02 03 4B 60 44 00 1F  | Start → 0x0344 00 1F", Diagnostics.maskMacs("> FF 03 00 02 03 4B 60 44 00 1F  | Start → 0x0344 00 1F"))
    }

    @Test fun reportHasInfoAndOnlyTheLastLogLines() {
        val log = (1..100).joinToString("\n") { "line $it 11:22:33:44:55:66" }
        val r = Diagnostics.report(listOf("App" to "1.0", "Android" to null), EarbudState(left = Battery(80, false)), log, logLines = 3)
        assertTrue(r.contains("App: 1.0") && r.contains("Android: –") && r.contains("L 80"))
        assertTrue(r.contains("line 100 …:55:66"))
        assertFalse(r.contains("line 97 "))
        assertFalse(r.contains("11:22:33"))
    }
}
