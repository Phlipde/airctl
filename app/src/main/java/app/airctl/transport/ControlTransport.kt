package app.airctl.transport

import kotlinx.coroutines.flow.Flow

interface ControlTransport {
    suspend fun connect()
    suspend fun send(bytes: ByteArray)
    /** Raw byte chunks as they arrive; completes when the link closes. Collect once. */
    val incoming: Flow<ByteArray>
    fun close()
}
