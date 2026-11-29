package app.airctl.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

/** RFCOMM link to the earbuds' GAIA server (channel 1 in the capture). Caller must hold BLUETOOTH_CONNECT. */
@SuppressLint("MissingPermission")
class RfcommTransport(private val device: BluetoothDevice) : ControlTransport {
    @Volatile private var socket: BluetoothSocket? = null

    override suspend fun connect() = withContext(Dispatchers.IO) {
        var last: IOException? = null
        for (uuid in UUIDS) {
            val s = device.createRfcommSocketToServiceRecord(uuid)
            try {
                s.connect()
                socket = s
                return@withContext
            } catch (e: IOException) {
                runCatching { s.close() }
                last = e
            }
        }
        throw IOException("RFCOMM-Verbindung fehlgeschlagen (${last?.message})", last)
    }

    override suspend fun send(bytes: ByteArray) = withContext(Dispatchers.IO) {
        val s = socket ?: throw IOException("Nicht verbunden")
        s.outputStream.write(bytes)
        s.outputStream.flush()
    }

    override val incoming: Flow<ByteArray> = flow {
        val input = socket?.inputStream ?: throw IOException("Nicht verbunden")
        val buf = ByteArray(1024)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            emit(buf.copyOf(n))
        }
    }.flowOn(Dispatchers.IO)

    override fun close() {
        runCatching { socket?.close() }
        socket = null
    }

    private companion object {
        // Official app uses the SPP UUID; the earbuds only list the GAIA v3 UUID, so that is the fallback.
        val UUIDS = listOf(
            UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"),
            UUID.fromString("0000eb07-d102-11e1-9b23-00025b00a5a5"),
        )
    }
}
