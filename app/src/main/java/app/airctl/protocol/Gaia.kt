package app.airctl.protocol

/** GAIA v3 over RFCOMM as used by the Libratone AIR+ 3. See docs/PROTOCOL.md. */
object Gaia {
    const val VENDOR_LIBRATONE = 0x034B

    enum class Type { COMMAND, NOTIFICATION, RESPONSE, ERROR }

    /** Libratone's internal 16-bit command number (v2) -> GAIA v3 command field. */
    fun v3Command(v2: Int, type: Type = Type.COMMAND): Int {
        val feature = (v2 shr 7) shl 3
        return (feature shl 9) or (type.ordinal shl 7) or (v2 and 0x7F)
    }

    fun encode(v2: Int, payload: ByteArray = ByteArray(0)): ByteArray {
        require(payload.size <= 254) { "Payload max. 254 Bytes" }
        val cmd = v3Command(v2)
        return byteArrayOf(
            0xFF.toByte(), 0x03, 0x00, payload.size.toByte(),
            (VENDOR_LIBRATONE shr 8).toByte(), VENDOR_LIBRATONE.toByte(),
            (cmd shr 8).toByte(), cmd.toByte(),
        ) + payload
    }

    /** Commands our app never sends: reset, firmware update, pairing/TWS changes, device removal, renaming. */
    val BLOCKED: Set<Int> = setOf(
        0x0105, 0x0107, 0x011C, 0x011F, 0x0326, 0x0327, 0x0328,
        0x0343, 0x0100, 0x0330, 0x0101, 0x0351, 0x0122,
    )

    fun isBlocked(v2: Int) = v2 in BLOCKED
}

class Packet(
    val vendor: Int, val type: Gaia.Type, val feature: Int, val command: Int, val payload: ByteArray,
    val raw: ByteArray = ByteArray(0),
) {
    /** Libratone command number, the same for a command and its response/notification. */
    val v2: Int get() = command + (feature shl 4)
}

/** Reassembles GAIA frames from an RFCOMM byte stream that may split or merge frames. */
class FrameParser {
    private var buf = ByteArray(0)

    fun feed(chunk: ByteArray): List<Packet> {
        buf += chunk
        val out = mutableListOf<Packet>()
        while (true) {
            val sof = buf.indexOfFirst { it == 0xFF.toByte() }
            if (sof < 0) { buf = ByteArray(0); break }
            if (sof > 0) buf = buf.copyOfRange(sof, buf.size)
            if (buf.size < 4) break
            val flags = buf[2].u()
            if (buf[1].u() != 0x03 || flags and 0x02 != 0) { buf = buf.copyOfRange(1, buf.size); continue }
            val len = buf[3].u()
            val total = 8 + len + (flags and 0x01)
            if (buf.size < total) break
            val vendor = (buf[4].u() shl 8) or buf[5].u()
            val cmd = (buf[6].u() shl 8) or buf[7].u()
            out += Packet(vendor, Gaia.Type.entries[(cmd shr 7) and 0x3], cmd shr 9, cmd and 0x7F, buf.copyOfRange(8, 8 + len), buf.copyOfRange(0, total))
            buf = buf.copyOfRange(total, buf.size)
        }
        return out
    }
}

internal fun Byte.u() = toInt() and 0xFF

fun ByteArray.hex(): String = joinToString(" ") { "%02X".format(it) }

fun parseHex(s: String): ByteArray {
    val clean = s.filter { !it.isWhitespace() }
    require(clean.length % 2 == 0 && clean.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) { "Ungültiges Hex: $s" }
    return ByteArray(clean.length / 2) { clean.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}
