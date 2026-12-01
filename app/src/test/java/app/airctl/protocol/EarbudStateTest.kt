package app.airctl.protocol

import org.junit.Assert.assertEquals
import org.junit.Test

/** Payloads from the S25 console log and the Pixel capture; device names/MACs replaced by fakes. */
class EarbudStateTest {
    private fun state(vararg frames: String): EarbudState =
        frames.fold(EarbudState()) { s, f -> FrameParser().feed(parseHex(f)).fold(s) { acc, p -> acc.apply(p) } }

    @Test fun battery() {
        val s = state("FF 03 00 03 03 4B 61 03 E4 64 32")
        assertEquals(Battery(100, true), s.left)
        assertEquals(Battery(100, false), s.right)
        assertEquals(Battery(50, false), s.case)
        // S25 2026-12-01: "00 64 00" glitch between real frames keeps the previous bud and case values
        val g = state("FF 03 00 03 03 4B 61 03 E4 64 5A", "FF 03 00 03 03 4B 61 03 00 64 00")
        assertEquals(Battery(100, true), g.left)
        assertEquals(Battery(90, false), g.case)
    }

    @Test fun ancFromResponseAndNotification() {
        assertEquals(Anc(Codes.ANC_TRANSPARENT, 0), state("FF 03 00 06 03 4B 31 20 01 00 00 00 64 05").anc)
        assertEquals(Anc(Codes.ANC_ON, 0), state("FF 03 00 06 03 4B 70 F7 03 00 00 00 64 05").anc)
        // S25 test 2026-11-30: adaptive mode read back after SET 0x0120 07
        assertEquals("Auto", state("FF 03 00 06 03 4B 31 20 07 00 00 64 64 05").anc!!.label)
    }

    @Test fun offIsAncAtZero() {
        assertEquals("0 %", Anc(Codes.ANC_ON, 0).label)
        assertEquals("Geräuschreduzierung", Anc(Codes.ANC_ON, 1).label)
        // Transparency always reports strength 0; that is not "0 %"
        assertEquals("Transparenz", Anc(Codes.ANC_TRANSPARENT, 0).label)
    }

    @Test fun eqAndFirmwareAndProtect() {
        val s = state(
            "FF 03 00 05 03 4B 31 04 09 00 00 00 00",
            "FF 03 00 03 03 4B 61 05 00 09 0A",
            "FF 03 00 0C 03 4B 61 01 80 00 01 15 01 00 01 15 00 00 00 3C",
            "FF 03 00 01 03 4B 31 26 01",
        )
        assertEquals(0x09, s.eqPreset)
        assertEquals(listOf(0x00, 0x09, 0x0A), s.eqPresets)
        assertEquals("L 277 · R 277 · Case 60", s.firmware)
        assertEquals("277", s.firmwareShort)
        assertEquals("L 277 / R 276", s.copy(firmware = "L 277 · R 276 · Case 60").firmwareShort)
        assertEquals(true, s.batteryProtect)
    }

    @Test fun gestures() {
        val s = state("FF 03 00 0C 03 4B 31 21 01 02 02 01 03 14 02 02 06 02 03 06")
        assertEquals(Gesture(1, 3, 0x14), s.gestures[1])
        assertEquals(4, s.gestures.size)
    }

    @Test fun gestureCapabilities() {
        val s = state("FF 03 00 0C 03 4B 61 3B 01 02 00 1B 20 FC 01 03 00 1B 20 FE")
        val double = Codes.actionsFor(s.gestureCaps[1 to 2])
        val triple = Codes.actionsFor(s.gestureCaps[1 to 3])
        assertEquals(false, 0x01 in double)
        assertEquals(true, 0x01 in triple)
        assertEquals(setOf(0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x0D, 0x10, 0x11, 0x13, 0x14), double.keys)
    }

    @Test fun switchDeviceSetter() {
        val (v2, p) = Setters.switchDevice("AA:BB:CC:DD:EE:FF")
        assertEquals("FF 03 00 06 03 4B 60 45 AA BB CC DD EE FF", Gaia.encode(v2, p).hex())
    }

    @Test fun serialColourWearAndMesh() {
        // Serial "2338-W4061600-53" (shortened fake), wear detect on, mesh counter 0x033A (from the capture)
        val serial = "2338-W4061600-53".toByteArray().joinToString(" ") { "%02X".format(it) }
        val s = state(
            "FF 03 00 10 03 4B 61 02 $serial",
            "FF 03 00 01 03 4B 31 08 01",
            "FF 03 00 02 03 4B 61 5F 03 3A",
        )
        assertEquals("black", s.color)
        assertEquals(true, s.wearDetect)
        assertEquals(826, s.meshUnits)
        assertEquals(137, s.meshHours)
        assertEquals("01 08 00", Setters.wearDetect(false).let { "%02X %02X".format(it.first shr 8, it.first and 0xFF) + " " + it.second.hex() })
    }

    @Test fun heroImageFollowsWearState() {
        val inCase = BudStatus(0x1000); val inEar = BudStatus(0x2000); val b = Battery(80, false)
        val both = EarbudState(left = b, right = b, leftStatus = inCase, rightStatus = inCase)
        assertEquals("caseopen", both.heroImage(true))
        assertEquals("caseclose", both.copy(caseOpen = false).heroImage(true))
        assertEquals("caseclose", both.heroImage(false))
        val left = EarbudState(left = b, right = b, leftStatus = inCase, rightStatus = inEar)
        assertEquals("lincase", left.heroImage(true))
        assertEquals("lincaseclose", left.copy(caseOpen = false).heroImage(true))
        assertEquals("rincase", EarbudState(left = b, right = b, leftStatus = inEar, rightStatus = inCase).heroImage(true))
        assertEquals("master", EarbudState(left = b, right = b, leftStatus = inEar, rightStatus = inEar).heroImage(true))
        assertEquals("lostl", EarbudState(right = b).heroImage(true))
        // Case state from the S25 log: 50 %, lid open
        assertEquals(true, state("FF 03 00 02 03 4B 61 0A 32 01").caseOpen)
    }

    @Test fun customEq() {
        val (v2, p) = Setters.eqCustom(2, -3)
        assertEquals(0x0104, v2)
        assertEquals("0D 02 FD", p.hex())
        assertEquals("0D 03 FD", Setters.eqCustom(9, -9).second.hex()) // clamped to the 7 steps
        // GET 0x0184 response: preset 0D, bass +2, treble -3
        val s = state("FF 03 00 05 03 4B 31 04 0D 02 FD 00 00")
        assertEquals(Codes.EQ_CUSTOM, s.eqPreset)
        assertEquals(2 to -3, s.eqCustom)
    }

    @Test fun colorAndRemoveSetters() {
        // Same layout as the captured 0x0351: MAC + colour per device, all devices
        val devs = listOf(PairedDevice("Phone", "11:22:33:44:55:66", 7, 1), PairedDevice("Laptop", "AA:BB:CC:DD:EE:FF", 1, 5))
        val (v2, p) = Setters.deviceColors(devs)
        assertEquals(0x0351, v2)
        assertEquals("11 22 33 44 55 66 01 AA BB CC DD EE FF 05", p.hex())
        val (r, rp) = Setters.removeDevice("AA:BB:CC:DD:EE:FF")
        assertEquals(0x0343, r)
        assertEquals("AA BB CC DD EE FF", rp.hex())
    }

    @Test fun multipointSetterAndReadBack() {
        assertEquals(0x0361 to "01", Setters.multipoint(true).let { it.first to it.second.hex() })
        assertEquals("00", Setters.multipoint(false).second.hex())
        // S25 read test 2026-11-30: GET 0x0362 → 01
        assertEquals(true, state("FF 03 00 01 03 4B 61 62 01").multipoint)
        assertEquals(false, state("FF 03 00 01 03 4B 61 62 00").multipoint)
    }

    @Test fun readBackPairs() {
        assertEquals(0x01A0, Setters.readBack(Setters.anc(Codes.ANC_ON, 50).first))
        assertEquals(0x0184, Setters.readBack(Setters.eq(9).first))
        assertEquals(0x0188, Setters.readBack(Setters.wearDetect(true).first))
        assertEquals(0x0362, Setters.readBack(Setters.multipoint(true).first))
        assertEquals(null, Setters.readBack(0x0351))
    }

    @Test fun wearStateFromStatusAndNotification() {
        // S25 console log: both in ear (left primary), then left reported in case
        val s = state("FF 03 00 06 03 4B 61 04 80 20 08 01 20 00")
        assertEquals(true, s.leftStatus!!.inEar)
        assertEquals(true, s.leftStatus!!.primary)
        assertEquals(true, s.rightStatus!!.inEar)
        val t = s.apply(FrameParser().feed(parseHex("FF 03 00 03 03 4B 70 D3 80 10 08")).single())
        assertEquals("im Case", t.leftStatus!!.label)
        assertEquals("im Ohr", t.rightStatus!!.label)
    }

    @Test fun deviceList() {
        // "Phone" (5) + MAC + active/colour 1, "Laptop" (6) + MAC + not connected/colour 2
        val payload = "00 0D 50 68 6F 6E 65 11 22 33 44 55 66 03 01 0E 4C 61 70 74 6F 70 AA BB CC DD EE FF 01 02"
        val len = parseHex(payload).size
        val s = state("FF 03 00 %02X 03 4B 61 44 %s".format(len, payload))
        assertEquals(PairedDevice("Phone", "11:22:33:44:55:66", 3, 1), s.devices[0])
        assertEquals(PairedDevice("Laptop", "AA:BB:CC:DD:EE:FF", 1, 2), s.devices[1])
    }

    @Test fun ignoresCommandsErrorsAndBrokenLists() {
        val s = state("FF 03 00 03 03 4B 60 03 E4 64 32", "FF 03 00 01 03 4B 61 8A 06", "FF 03 00 03 03 4B 61 44 00 20 41")
        assertEquals(EarbudState(), s)
    }

    @Test fun settersMatchCapture() {
        val (v2, p) = Setters.anc(Codes.ANC_ON, 100)
        assertEquals("FF 03 00 05 03 4B 20 20 03 00 00 64 64", Gaia.encode(v2, p).hex())
        val (g, gp) = Setters.gesture(Gesture(1, 2, 0x05))
        assertEquals("FF 03 00 03 03 4B 20 21 01 02 05", Gaia.encode(g, gp).hex())
        val (b, bp) = Setters.batteryProtect(true)
        assertEquals("FF 03 00 01 03 4B 20 26 01", Gaia.encode(b, bp).hex())
    }
}
