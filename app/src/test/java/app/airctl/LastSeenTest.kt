package app.airctl

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LastSeenTest {
    @Test fun survivesStorageInEveryLocale() {
        val default = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY) // decimal comma
            for (seen in listOf(LastSeen(1_000), LastSeen(1_000, Place(52.520008, -0.0005, 30)))) assertEquals(seen, LastSeen.decode(seen.encode()))
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test fun coordinatesNeverUseExponents() = assertEquals("51.477900,-0.000500", Place(51.4779, -0.0005, 30).coordinates)

    @Test fun brokenValuesAreIgnored() {
        assertNull(LastSeen.decode(null))
        assertNull(LastSeen.decode("x"))
        assertEquals(LastSeen(5), LastSeen.decode("5,52.5,x,30"))
    }
}
