package app.airctl.transport

import app.airctl.protocol.FrameParser
import app.airctl.protocol.Packet
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Connection states (PRD 6.1). */
sealed interface LinkState {
    data object Disconnected : LinkState
    /** Opening the socket; automatic retries count up [attempt]. */
    data class Connecting(val attempt: Int = 1) : LinkState
    /** Socket open, waiting for the earbuds' first frame. */
    data object Checking : LinkState
    /** The earbuds answered. */
    data object Connected : LinkState
    /** A manual attempt failed or the earbuds stayed silent; stays until the next attempt. */
    data class Failed(val error: Exception) : LinkState
}

/** Short status line under the device name; stays visible after the error card is dismissed. */
val LinkState.label: String
    get() = when (this) {
        LinkState.Disconnected -> "Getrennt"
        is LinkState.Connecting -> if (attempt > 1) "Verbinde … (Versuch $attempt)" else "Verbinde …"
        LinkState.Checking -> "Prüfe Earbuds …"
        LinkState.Connected -> "Verbunden"
        is LinkState.Failed -> "Verbindung fehlgeschlagen"
    }

/**
 * The control connection without Android: open, check, read, retry. [open] builds a fresh transport per attempt.
 * Automatic retries keep the state at Connecting between attempts, so the UI does not flicker.
 */
class Link(
    private val scope: CoroutineScope,
    private val open: () -> ControlTransport,
    /** Socket is open (state Checking): send the start reads here. */
    private val onOpen: () -> Unit,
    private val onPacket: (Packet) -> Unit,
    /** Every [tickMs] while connected. */
    private val onTick: () -> Unit = {},
    private val log: (String) -> Unit = {},
    private val checkTimeoutMs: Long = 8_000,
    private val tickMs: Long = 60_000,
    private val dropRetries: List<Long> = listOf(2_000L, 5_000L, 10_000L),
) {
    private val _state = MutableStateFlow<LinkState>(LinkState.Disconnected)
    val state: StateFlow<LinkState> = _state

    private var transport: ControlTransport? = null
    private var job: Job? = null
    /** Set by a user disconnect: no automatic reconnect until the user or the system asks again. */
    private var userDisconnected = false

    val isOpen get() = transport != null

    /** User tap: one attempt; a failure stays visible as [LinkState.Failed]. */
    fun connect() {
        userDisconnected = false
        start(listOf(0L), manual = true)
    }

    /** Automatic attempts after each delay; a final failure ends quietly in Disconnected. [force] lifts a user disconnect. */
    fun reconnect(delays: List<Long>, force: Boolean = false) {
        if (force) userDisconnected = false
        if (!userDisconnected) start(delays, manual = false)
    }

    fun disconnect(byUser: Boolean) {
        if (byUser) userDisconnected = true
        job?.cancel()
        job = null
        transport?.close()
        transport = null
        _state.value = LinkState.Disconnected
    }

    /** False if no socket is open; an [IOException] means the link is broken. */
    suspend fun send(frame: ByteArray): Boolean {
        val t = transport ?: return false
        t.send(frame)
        return true
    }

    private fun start(delays: List<Long>, manual: Boolean) {
        if (transport != null) return // already open
        job?.cancel()
        _state.value = LinkState.Connecting()
        job = scope.launch {
            for ((i, d) in delays.withIndex()) {
                delay(d)
                _state.value = LinkState.Connecting(i + 1)
                val t = open()
                try {
                    t.connect()
                } catch (e: IOException) {
                    t.close()
                    log("Verbindungsversuch ${i + 1} fehlgeschlagen (${e.message})")
                    if (i == delays.lastIndex) _state.value = if (manual) LinkState.Failed(e) else LinkState.Disconnected
                    continue
                } catch (e: SecurityException) {
                    _state.value = LinkState.Failed(e)
                    return@launch
                }
                run(t)
                return@launch
            }
        }
    }

    private suspend fun run(t: ControlTransport) {
        transport = t
        _state.value = LinkState.Checking
        var silent = false
        coroutineScope {
            val check = launch {
                delay(checkTimeoutMs)
                silent = true
                t.close()
            }
            val ticker = launch {
                while (true) {
                    delay(tickMs)
                    if (_state.value == LinkState.Connected) onTick()
                }
            }
            onOpen()
            val parser = FrameParser()
            try {
                t.incoming.collect { chunk ->
                    for (p in parser.feed(chunk)) {
                        if (_state.value == LinkState.Checking) {
                            check.cancel()
                            _state.value = LinkState.Connected
                        }
                        onPacket(p)
                    }
                }
            } catch (e: IOException) {
                // socket closed: handled below
            }
            check.cancel()
            ticker.cancel()
        }
        if (transport !== t) return // closed by disconnect()
        transport = null
        t.close()
        if (silent) {
            log("Earbuds antworten nicht.")
            _state.value = LinkState.Failed(IOException("Earbuds antworten nicht"))
        } else {
            log("Verbindung getrennt.")
            // Straight to Connecting (no Disconnected in between) unless the user ended it
            if (userDisconnected) _state.value = LinkState.Disconnected else reconnect(dropRetries)
        }
    }
}
