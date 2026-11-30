package app.airctl.protocol

/** A preset button. [payload] is evaluated at send time (battery needs the current time). */
class Command(val label: String, val v2: Int, val writes: Boolean = false, val payload: () -> ByteArray = { ByteArray(0) })

object Commands {
    fun unixTime(): ByteArray {
        val t = (System.currentTimeMillis() / 1000).toInt()
        return byteArrayOf((t shr 24).toByte(), (t shr 16).toByte(), (t shr 8).toByte(), t.toByte())
    }

    private fun bytes(vararg b: Int) = { ByteArray(b.size) { b[it].toByte() } }

    val read = listOf(
        Command("Akku", 0x0303, payload = ::unixTime),
        Command("Firmware", 0x0301),
        Command("ANC lesen", 0x01A0),
        Command("EQ lesen", 0x0184),
        Command("EQ-Liste", 0x0305),
        Command("Gesten", 0x01A1),
        Command("Opt. Laden", 0x01A6),
        Command("Multipoint", 0x0362),
    )

    // All confirmed in the HCI capture (docs/PROTOCOL.md); enabled only after an explicit switch in the UI.
    val write = listOf(
        Command("Transparenz", 0x0120, true, bytes(0x01, 0x00, 0x00, 0x64, 0x64)),
        Command("ANC max", 0x0120, true, bytes(0x03, 0x00, 0x00, 0x64, 0x64)),
        Command("ANC min", 0x0120, true, bytes(0x03, 0x00, 0x00, 0x00, 0x64)),
        Command("Sport", 0x0120, true, bytes(0x06, 0x00, 0x00, 0x64, 0x64)),
        Command("EQ Natürlich", 0x0104, true, bytes(0x00)),
        Command("EQ Bass", 0x0104, true, bytes(0x09)),
        Command("EQ Gesang", 0x0104, true, bytes(0x0A)),
    )

    val names: Map<Int, String> = mapOf(
        0x0301 to "Firmware", 0x0302 to "Seriennummer", 0x0303 to "Akku", 0x0304 to "Status",
        0x0305 to "EQ-Liste", 0x0337 to "Alle Infos", 0x0342 to "Geräteliste", 0x0344 to "Geräteliste+MAC",
        0x0362 to "Multipoint", 0x0188 to "Trageerkennung", 0x030A to "Case", 0x03D4 to "Case-Meldung", 0x035F to "Gitter-Zähler", 0x0108 to "Trageerkennung setzen", 0x035E to "Gitter-Zähler zurücksetzen", 0x0184 to "EQ", 0x0104 to "EQ setzen", 0x01A0 to "ANC", 0x0120 to "ANC setzen",
        0x01A1 to "Gesten", 0x0121 to "Geste setzen", 0x01A6 to "Opt. Laden", 0x0126 to "Opt. Laden setzen",
        0x03F7 to "ANC-Meldung",
    )
}

object Decoder {
    private val ancModes = mapOf(0x01 to "Transparenz", 0x03 to "ANC", 0x06 to "Sport", 0x07 to "Auto")
    private val eqPresets = mapOf(0x00 to "Natürlich", 0x09 to "Bass", 0x0A to "Gesang", 0x0D to "Eigener EQ")
    private val gestureActions = mapOf(0x02 to "Play/Pause", 0x04 to "Lautstärke −", 0x05 to "Vorheriger", 0x06 to "Nächster", 0x14 to "Modus NC↔Sport")

    fun describe(p: Packet): String {
        val name = Commands.names[p.v2] ?: "0x%04X".format(p.v2)
        if (p.vendor != Gaia.VENDOR_LIBRATONE) return "Fremder Vendor 0x%04X: %s".format(p.vendor, p.payload.hex())
        val b = p.payload.map { it.u() }
        val detail = when {
            p.type == Gaia.Type.ERROR -> "Fehler ${b.firstOrNull()?.let { "0x%02X".format(it) } ?: "?"}"
            p.type == Gaia.Type.RESPONSE && b.isEmpty() -> "OK"
            p.v2 == 0x0303 && b.size == 3 -> b.zip(listOf("L", "R", "Case")).joinToString(" · ") { (v, s) ->
                "$s ${v and 0x7F} %" + if (v and 0x80 != 0) " ⚡" else ""
            }
            (p.v2 == 0x01A0 || p.v2 == 0x03F7) && b.size >= 4 -> "${ancModes[b[0]] ?: "Modus 0x%02X".format(b[0])}, Stärke ${b[3]}"
            p.v2 == 0x0184 && b.isNotEmpty() -> "Preset ${eqPresets[b[0]] ?: "0x%02X".format(b[0])}" +
                (if (b.size >= 3) ", Bass ${b[1].toByte()}, Höhen ${b[2].toByte()}" else "")
            p.v2 == 0x01A6 && b.size == 1 -> if (b[0] == 1) "an" else "aus"
            p.v2 == 0x01A1 && b.size % 3 == 0 -> b.chunked(3).joinToString(" · ") { (side, tap, action) ->
                "${if (side == 1) "L" else "R"}${if (tap == 2) "2×" else "3×"} ${gestureActions[action] ?: "0x%02X".format(action)}"
            }
            else -> p.payload.hex()
        }
        return "$name ${p.type.name.lowercase()}: $detail"
    }
}
