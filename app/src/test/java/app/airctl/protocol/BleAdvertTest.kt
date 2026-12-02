package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Frames built from the layout in docs/PROTOCOL.md (no phone capture yet); serial bytes are zeros. */
class BleAdvertTest {
    private fun frame(type: Int, flags: Int, l: Int, r: Int, c: Int) =
        byteArrayOf(type.toByte(), flags.toByte(), (flags shr 8).toByte(), 0xDD.toByte(), 0xEE.toByte(), 0xFF.toByte(), l.toByte(), r.toByte(), c.toByte()) + ByteArray(10)

    @Test fun lidOpenLeftInCaseRightOut() {
        // left + right present, case data ok, left in case, lid open, BT classic connected
        val a = BleAdvert.parse(frame(0x06, 0x04 or 0x08 or 0x10 or 0x20 or 0x80 or 0x100, 0x80 or 55, 80, 40))!!
        assertEquals(Battery(55, true), a.left)
        assertEquals(Battery(80, false), a.right)
        assertEquals(Battery(40, false), a.case)
        assertTrue(a.leftInCase)
        assertFalse(a.rightInCase)
        assertEquals(true, a.caseOpen)
        assertEquals("DD:EE:FF", a.macTail)
        assertTrue(a.matches("c4:67:b5:dd:ee:ff"))
        assertFalse(a.matches("C4:67:B5:DD:EE:00"))
        // Same picture rules as with a connection
        assertEquals("lincase", a.toState().heroImage(true))
    }

    @Test fun caseChargingAndClosed() {
        val a = BleAdvert.parse(frame(0x04, 0x04 or 0x08 or 0x10 or 0x20 or 0x40 or 0x1000, 100, 100, 70))!!
        assertEquals(Battery(70, true), a.case)
        assertEquals(false, a.caseOpen)
        assertEquals("caseclose", a.toState().heroImage(true))
    }

    @Test fun missingPartsAndOtherTypes() {
        // Case data not valid: no case value, lid unknown; right bud absent
        val a = BleAdvert.parse(frame(0x06, 0x04, 30, 0, 0))!!
        assertNull(a.case)
        assertNull(a.caseOpen)
        assertNull(a.right)
        assertEquals(Battery(30, false), a.left)
        // Speakers / older AIR+ use other types; too short is ignored
        assertNull(BleAdvert.parse(frame(0x03, 0x1C, 50, 50, 50)))
        assertNull(BleAdvert.parse(byteArrayOf(0x06, 0, 0)))
    }
}
