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
