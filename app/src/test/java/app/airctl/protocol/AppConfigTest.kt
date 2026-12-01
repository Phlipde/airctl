package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppConfigTest {
    private val full = AppConfig(
        background = true, notification = false, batterySaver = true,
        devices = mapOf("11:22:33:44:55:66" to DeviceMeta("Telefon", DeviceType.Phone)),
        anc = Anc(Codes.ANC_ON, 60), eqPreset = 0x09,
        gestures = listOf(Gesture(1, 2, 0x02), Gesture(2, 3, 0x14)),
        wearDetect = true, batteryProtect = false,
    )

    @Test fun roundTrip() {
        assertEquals(full, AppConfig.decode(full.encode()))
        assertEquals(AppConfig(), AppConfig.decode(AppConfig().encode()))
    }

    @Test fun versionAndJunk() {
        assertNull(AppConfig.decode("hello"))
        assertNull(AppConfig.decode("airctl-config 2\napp.background=true"))
        // CRLF, unknown keys and broken values are skipped
        val c = AppConfig.decode("airctl-config 1\r\nfuture.key=1\r\nearbuds.anc=3\r\napp.background=true\r\n")
        assertEquals(AppConfig(background = true), c)
    }

    @Test fun summaryNamesWhatChanges() {
        assertEquals(7, full.summary().size)
        assertEquals("Geräuschsteuerung: Geräuschreduzierung 60 %", full.summary()[2])
    }
}
