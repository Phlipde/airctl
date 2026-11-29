package app.airctl.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.airctl.protocol.Command
import app.airctl.protocol.Anc
import app.airctl.protocol.Commands
import app.airctl.protocol.Decoder
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture
import app.airctl.protocol.Setters
import app.airctl.protocol.FrameParser
import app.airctl.protocol.Gaia
import app.airctl.protocol.hex
import app.airctl.protocol.parseHex
import app.airctl.transport.ControlTransport
import app.airctl.transport.RfcommTransport
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Device(val name: String, val address: String)

data class LogEntry(val time: String, val outgoing: Boolean, val hex: String, val text: String)

data class UiState(
    val hasPermission: Boolean = false,
    val devices: List<Device> = emptyList(),
    val selected: Device? = null,
    val connected: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val writesEnabled: Boolean = false,
    val log: List<LogEntry> = emptyList(),
    val earbuds: EarbudState = EarbudState(),
)

@SuppressLint("MissingPermission") // every Bluetooth call is behind the hasPermission check in refresh()
class EarbudsViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    private val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter
    private var transport: ControlTransport? = null
    private var readJob: Job? = null
    private var autoConnectTried = false
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    fun refresh() {
        val granted = ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        val error = when {
            !granted -> null
            adapter == null -> "Dieses Gerät hat kein Bluetooth."
            !adapter.isEnabled -> "Bluetooth ist aus. Bitte einschalten."
            else -> null
        }
        val devices = if (granted && adapter?.isEnabled == true) {
            adapter.bondedDevices.map { Device(it.name ?: it.address, it.address) }
                .sortedWith(compareByDescending<Device> { it.name.contains("AIR", ignoreCase = true) }.thenBy { it.name })
        } else emptyList()
        _state.update { s ->
            val selected = s.selected?.takeIf { it in devices } ?: devices.firstOrNull { it.name.contains("AIR+ 3", true) }
            s.copy(
                hasPermission = granted,
                devices = devices,
                selected = selected,
                error = error ?: if (granted && devices.isNotEmpty() && selected == null)
                    "Keine „AIR+ 3“ gekoppelt. Bitte in den Bluetooth-Einstellungen koppeln oder im Debug-Tab auswählen." else s.error,
            )
        }
        // Connect once on start; later reconnects stay manual so a busy channel does not loop
        val s = _state.value
        if (!autoConnectTried && s.selected != null && !s.connected && !s.busy) {
            autoConnectTried = true
            connect()
        }
    }

    fun select(device: Device) = _state.update { it.copy(selected = device, error = null) }

    fun setWritesEnabled(enabled: Boolean) = _state.update { it.copy(writesEnabled = enabled) }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun clearLog() = _state.update { it.copy(log = emptyList()) }

    fun connect() {
        val device = _state.value.selected ?: return
        val bt = adapter ?: return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val t = RfcommTransport(bt.getRemoteDevice(device.address))
            try {
                t.connect()
            } catch (e: IOException) {
                _state.update {
                    it.copy(busy = false, error = "Verbindung fehlgeschlagen. Ist die Libratone-App noch aktiv? " +
                        "Bitte unter Einstellungen → Apps → Libratone „Beenden erzwingen“ und erneut versuchen. " +
                        "Sind die Earbuds verbunden (aus dem Case genommen)?\n(${e.message})")
                }
                return@launch
            } catch (e: SecurityException) {
                _state.update { it.copy(busy = false, error = "Bluetooth-Berechtigung fehlt.") }
                return@launch
            }
            transport = t
            note("Verbunden mit ${device.name}")
            _state.update { it.copy(busy = false, connected = true, earbuds = EarbudState()) }
            readJob = launch {
                val parser = FrameParser()
                try {
                    t.incoming.collect { chunk ->
                        for (p in parser.feed(chunk)) {
                            _state.update { it.copy(earbuds = it.earbuds.apply(p)) }
                            add(LogEntry(now(), false, p.raw.hex(), Decoder.describe(p)))
                        }
                    }
                } catch (e: IOException) {
                    // socket closed: handled below
                }
                if (transport === t) disconnect("Verbindung getrennt.")
            }
            // Battery, ANC and firmware arrive unasked right after connecting; the rest must be read
            for ((v2, payload) in listOf(0x0184 to "", 0x0305 to "", 0x01A1 to "", 0x01A6 to "", 0x033B to "", 0x0344 to "001F")) {
                sendFrame(v2, parseHex(payload), "Start")
            }
        }
    }

    fun refreshBattery() = sendFrame(0x0303, Commands.unixTime(), "Akku")

    fun setAnc(mode: Int, level: Int) =
        write(Setters.anc(mode, level)) { it.copy(anc = Anc(mode, level)) }

    fun setEq(preset: Int) = write(Setters.eq(preset)) { it.copy(eqPreset = preset) }

    fun setGesture(g: Gesture) = write(Setters.gesture(g)) { s ->
        s.copy(gestures = s.gestures.map { if (it.side == g.side && it.tap == g.tap) g else it })
    }

    /** No optimistic update: the earbuds report the new state via 0x0344/0x0346. */
    fun switchDevice(mac: String) {
        val (v2, payload) = Setters.switchDevice(mac)
        sendFrame(v2, payload, "UI")
    }

    fun setBatteryProtect(on: Boolean) = write(Setters.batteryProtect(on)) { it.copy(batteryProtect = on) }

    /** Confirmed writes get no state echo from the earbuds, so the UI updates optimistically. */
    private fun write(cmd: Pair<Int, ByteArray>, update: (EarbudState) -> EarbudState) {
        if (transport == null) return
        _state.update { it.copy(earbuds = update(it.earbuds)) }
        sendFrame(cmd.first, cmd.second, "UI")
    }


    fun disconnect(reason: String = "Getrennt.") {
        readJob?.cancel()
        readJob = null
        transport?.close()
        transport = null
        note(reason)
        _state.update { it.copy(connected = false, busy = false) }
    }

    fun send(cmd: Command) {
        if (cmd.writes && !_state.value.writesEnabled) return
        sendFrame(cmd.v2, cmd.payload(), cmd.label)
    }

    /** Input: command number in hex, optionally followed by payload hex, e.g. "0303" or "0104 09". */
    fun sendRaw(input: String) {
        val parts = input.trim().split(Regex("\\s+"), limit = 2)
        val v2 = parts[0].toIntOrNull(16)
        if (v2 == null || v2 !in 0..0xFFFF) {
            _state.update { it.copy(error = "Format: Befehlsnummer (hex) und optional Payload, z. B. „0303“ oder „0104 09“.") }
            return
        }
        val payload = try {
            parts.getOrNull(1)?.let(::parseHex) ?: ByteArray(0)
        } catch (e: IllegalArgumentException) {
            _state.update { it.copy(error = e.message) }
            return
        }
        sendFrame(v2, payload, "Roh")
    }

    private fun sendFrame(v2: Int, payload: ByteArray, label: String) {
        if (Gaia.isBlocked(v2)) {
            _state.update { it.copy(error = "Befehl 0x%04X ist gesperrt (Reset/Update/Kopplung).".format(v2)) }
            return
        }
        val t = transport ?: return
        val frame = Gaia.encode(v2, payload)
        viewModelScope.launch {
            try {
                t.send(frame)
                add(LogEntry(now(), true, frame.hex(), "%s → 0x%04X %s".format(label, v2, payload.hex())))
            } catch (e: IOException) {
                disconnect("Senden fehlgeschlagen: ${e.message}")
            }
        }
    }

    fun logText(): String = _state.value.log.joinToString("\n") {
        "${it.time} ${if (it.outgoing) ">" else "<"} ${it.hex}  | ${it.text}"
    }

    private fun note(text: String) = add(LogEntry(now(), false, "", text))

    private fun add(entry: LogEntry) = _state.update { it.copy(log = it.log + entry) }

    private fun now() = LocalTime.now().format(timeFmt)

    override fun onCleared() {
        transport?.close()
    }
}
