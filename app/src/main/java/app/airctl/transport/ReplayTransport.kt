package app.airctl.transport

import app.airctl.protocol.parseHex
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Fake earbuds for the emulator: plays back frames recorded from the real earbuds (one hex frame per line).
 * On connect it sends the latest response/notification of every command; requests get the recorded response,
 * a SET in the 0x01xx block also becomes the answer of its GET so a read-back shows the new value.
 * shortcut: a SET is mirrored 1:1 into its GET response, fine for the simple settings; complex ones may differ.
 */
class ReplayTransport(lines: List<String>) : ControlTransport {
    private val latest = LinkedHashMap<Int, ByteArray>()
    private val out = Channel<ByteArray>(Channel.UNLIMITED)

    init {
        for (line in lines) {
            val f = runCatching { parseHex(line.trim()) }.getOrNull() ?: continue
            if (f.size < 8) continue
            val type = (field(f) shr 7) and 3
            if (type != TYPE_REQUEST && type != TYPE_ERROR) latest[field(f)] = f
        }
    }

    override suspend fun connect() {
        latest.values.forEach { out.send(it) }
    }

    override suspend fun send(bytes: ByteArray) {
        if (bytes.size < 8) return
        val req = field(bytes)
        val payload = bytes.copyOfRange(8, bytes.size)
        // Only the 0x01xx block pairs SET/GET by bit 7 (0x0120 ↔ 0x01A0, i.e. feature 16 ↔ 24)
        if (req shr 9 == 16 && payload.isNotEmpty()) latest[req + 0x1000 + RESPONSE] = frame(req + 0x1000 + RESPONSE, payload)
        out.send(latest[req + RESPONSE] ?: frame(req + RESPONSE, ByteArray(0)))
    }

    override val incoming: Flow<ByteArray> = out.receiveAsFlow()

    override fun close() {
        out.close()
    }

    private companion object {
        const val RESPONSE = 0x100
        const val TYPE_REQUEST = 0
        const val TYPE_ERROR = 3
        fun field(f: ByteArray) = (f[6].toInt() and 0xFF shl 8) or (f[7].toInt() and 0xFF)
        fun frame(field: Int, payload: ByteArray) =
            byteArrayOf(0xFF.toByte(), 0x03, 0x00, payload.size.toByte(), 0x03, 0x4B, (field shr 8).toByte(), field.toByte()) + payload
    }
}
