package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceMetaTest {
    @Test fun roundTripAndCleanup() {
        val all = mapOf(
            "11:22:33:44:55:66" to DeviceMeta("Mein\tTelefon", DeviceType.Phone),
            "AA:BB:CC:DD:EE:FF" to DeviceMeta(type = DeviceType.Laptop),
            "00:00:00:00:00:01" to DeviceMeta(),
        )
        val back = DeviceMeta.decode(DeviceMeta.encode(all))
        assertEquals(DeviceMeta("Mein Telefon", DeviceType.Phone), back["11:22:33:44:55:66"])
        assertEquals(DeviceMeta(null, DeviceType.Laptop), back["AA:BB:CC:DD:EE:FF"])
        assertEquals(2, back.size) // empty entries are dropped
        assertEquals(emptyMap<String, DeviceMeta>(), DeviceMeta.decode(null))
        val d = PairedDevice("Pixel", "11:22:33:44:55:66", 3, 1)
        assertEquals("Mein Telefon", d.shownName(back))
        assertEquals("Pixel", d.copy(mac = "FF:FF:FF:FF:FF:FF").shownName(back))
    }
}
