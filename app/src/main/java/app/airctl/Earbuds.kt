package app.airctl

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import app.airctl.protocol.Anc
import app.airctl.protocol.Command
import app.airctl.protocol.Codes
import app.airctl.protocol.Commands
import app.airctl.protocol.Decoder
import app.airctl.protocol.EarbudState
import app.airctl.protocol.FrameParser
import app.airctl.protocol.Gaia
import app.airctl.protocol.Gesture
import app.airctl.protocol.Setters
import app.airctl.protocol.hex
import app.airctl.protocol.parseHex
import app.airctl.transport.ControlTransport
import app.airctl.transport.RfcommTransport
import app.airctl.transport.ReplayTransport
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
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
    /** Keep the link in a foreground service with a battery notification. */
    val background: Boolean = false,
    /** Visible battery notification; when off the service's notification goes to a silent channel. */
    val showNotification: Boolean = false,
    /** On: only the values the earbuds push themselves; off: also ask every minute. */
    val batterySaver: Boolean = true,
    /** MAC of the device a switch (0x0345) was sent for, until 0x0346 answers. */
    val switching: String? = null,
)

/** One RFCOMM connection for the whole app: activity, service, tile and widget all share it. */
@SuppressLint("MissingPermission") // every Bluetooth call is behind the permission check in refresh()
class Earbuds(private val app: Application) {
    private val _state = MutableStateFlow(
        UiState(
            background = Prefs.of(app).getBoolean(Prefs.BACKGROUND, false),
            showNotification = Prefs.of(app).getBoolean(Prefs.SHOW_NOTIFICATION, false),
            batterySaver = Prefs.of(app).getBoolean(Prefs.BATTERY_SAVER, true),
        ),
    )
    val state: StateFlow<UiState> = _state

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter

    /** Debug build on the emulator (no earbuds there): play back frames recorded on a phone (assets/recording.txt). */
    private val demo = BuildConfig.DEBUG && Build.HARDWARE == "ranchu"
    /** Debug build on a phone: every received frame of the current connection, pulled with `adb run-as`. */
    private val recording = File(app.filesDir, "recording.txt").takeIf { BuildConfig.DEBUG && !demo }
    private val prefs = Prefs.of(app)
    private var transport: ControlTransport? = null
    private var readJob: Job? = null
    private var reconnectJob: Job? = null
    private var autoConnectTried = false
    private var userDisconnected = false
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    fun hasPermission() = demo ||
        ContextCompat.checkSelfPermission(app, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    fun refresh() {
        val granted = hasPermission()
        val error = when {
            !granted || demo -> null
            adapter == null -> "Dieses Gerät hat kein Bluetooth."
            !adapter.isEnabled -> "Bluetooth ist aus. Bitte einschalten."
            else -> null
        }
        val devices = if (demo) listOf(Device("AIR+ 3 (Aufnahme)", "00:00:00:00:00:00")) else if (granted && adapter?.isEnabled == true) {
            adapter.bondedDevices.map { Device(it.name ?: it.address, it.address) }
                .sortedWith(compareByDescending<Device> { it.name.contains("AIR", ignoreCase = true) }.thenBy { it.name })
        } else emptyList()
        val saved = prefs.getString(Prefs.ADDRESS, null)
        _state.update { s ->
            val selected = s.selected?.takeIf { it in devices }
                ?: devices.firstOrNull { it.address == saved }
                ?: devices.firstOrNull { it.name.contains("AIR+ 3", true) }
            s.copy(
                hasPermission = granted,
                devices = devices,
                selected = selected,
                error = error ?: if (granted && devices.isNotEmpty() && selected == null)
                    "Keine „AIR+ 3“ gekoppelt. Bitte in den Bluetooth-Einstellungen koppeln oder im Debug-Tab auswählen." else s.error,
            )
        }
        // Connect once on start; later reconnects come from link drops or the earbuds reappearing
        val s = _state.value
        if (!autoConnectTried && s.selected != null && !s.connected && !s.busy) {
            autoConnectTried = true
            connect()
        }
    }

    /** Called when Android reports a Bluetooth link to [address] (earbuds taken out of the case). */
    fun onLinkUp(address: String) {
        refresh()
        if (address != _state.value.selected?.address) return
        userDisconnected = false
        // The audio profiles come up first; give the earbuds a moment before opening RFCOMM
        scheduleReconnect(listOf(2_000L, 5_000L, 10_000L))
    }

    /** Used by the service: connect now, retrying while the earbuds' link settles. */
    fun ensureConnected() {
        refresh()
        userDisconnected = false
        if (!_state.value.connected) scheduleReconnect(listOf(300L, 3_000L, 8_000L, 15_000L))
    }

    fun setBackground(on: Boolean) {
        prefs.edit().putBoolean(Prefs.BACKGROUND, on).apply()
        _state.update { it.copy(background = on) }
    }

    fun setShowNotification(on: Boolean) {
        prefs.edit().putBoolean(Prefs.SHOW_NOTIFICATION, on).apply()
        _state.update { it.copy(showNotification = on) }
    }

    fun setBatterySaver(on: Boolean) {
        prefs.edit().putBoolean(Prefs.BATTERY_SAVER, on).apply()
        _state.update { it.copy(batterySaver = on) }
    }

    fun onLinkDown(address: String) {
        if (address == _state.value.selected?.address && _state.value.connected) disconnect("Earbuds getrennt.", byUser = false)
        reconnectJob?.cancel()
    }

    fun select(device: Device) = _state.update { it.copy(selected = device, error = null) }

    fun setWritesEnabled(enabled: Boolean) = _state.update { it.copy(writesEnabled = enabled) }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun clearLog() = _state.update { it.copy(log = emptyList()) }

    fun connect() {
        reconnectJob?.cancel()
        connectOnce()
    }

    private fun connectOnce(onFail: (() -> Unit)? = null) {
        val s = _state.value
        val device = s.selected ?: return
        val bt = adapter
        if (bt == null && !demo) return
        if (s.connected || s.busy || !hasPermission()) return
        userDisconnected = false
        _state.update { it.copy(busy = true, error = null) }
        scope.launch {
            val t = if (demo) ReplayTransport(app.assets.open("recording.txt").bufferedReader().readLines())
                else RfcommTransport(bt!!.getRemoteDevice(device.address))
            try {
                t.connect()
            } catch (e: IOException) {
                _state.update { it.copy(busy = false) }
                if (onFail != null) {
                    note("Verbindungsversuch fehlgeschlagen (${e.message})")
                    onFail()
                } else {
                    _state.update {
                        it.copy(error = "Verbindung fehlgeschlagen. Ist die Libratone-App noch aktiv? " +
                            "Bitte unter Einstellungen → Apps → Libratone „Beenden erzwingen“ und erneut versuchen. " +
                            "Sind die Earbuds verbunden (aus dem Case genommen)?\n(${e.message})")
                    }
                }
                return@launch
            } catch (e: SecurityException) {
                _state.update { it.copy(busy = false, error = "Bluetooth-Berechtigung fehlt.") }
                return@launch
            }
            transport = t
            prefs.edit().putString(Prefs.ADDRESS, device.address).apply()
            note("Verbunden mit ${device.name}")
            _state.update { it.copy(busy = false, connected = true, earbuds = EarbudState()) }
            recording?.writeText("")
            readJob = launch {
                val parser = FrameParser()
                launch {
                    while (transport === t) {
                        delay(60_000)
                        if (transport === t && !_state.value.batterySaver) refreshBattery()
                    }
                }
                try {
                    t.incoming.collect { chunk ->
                        for (p in parser.feed(chunk)) {
                            _state.update { it.copy(earbuds = it.earbuds.apply(p)) }
                            recording?.appendText(p.raw.hex() + "\n")
                            add(LogEntry(now(), false, p.raw.hex(), Decoder.describe(p)))
                            // Device states changed: read the list again (names + states)
                            if (p.v2 == 0x0346) sendFrame(0x0344, parseHex("001F"), "Wechsel")
                            // A switch is done once the target reports "connected" (03 or 07)
                            _state.update { s ->
                                val target = s.switching
                                if (target != null && s.earbuds.devices.any { it.mac == target && it.state and 0x03 == 0x03 }) s.copy(switching = null) else s
                            }
                        }
                    }
                } catch (e: IOException) {
                    // socket closed: handled below
                }
                if (transport === t) {
                    disconnect("Verbindung getrennt.", byUser = false)
                    scheduleReconnect(listOf(2_000L, 5_000L, 10_000L))
                }
            }
            // Battery, ANC and firmware arrive unasked right after connecting; the rest must be read
            for ((v2, payload) in listOf(0x0184 to "", 0x0305 to "", 0x01A1 to "", 0x01A6 to "", 0x033B to "", 0x0344 to "001F", 0x0362 to "", 0x0188 to "", 0x035F to "", 0x0302 to "")) {
                sendFrame(v2, parseHex(payload), "Start")
            }
        }
    }

    private fun scheduleReconnect(delays: List<Long>) {
        if (userDisconnected) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            for (d in delays) {
                delay(d)
                if (userDisconnected || _state.value.connected) return@launch
                var failed = false
                connectOnce(onFail = { failed = true })
                // wait for the attempt to finish
                while (_state.value.busy) delay(100)
                if (_state.value.connected || !failed) return@launch
            }
        }
    }

    fun refreshBattery() = sendFrame(0x0303, Commands.unixTime(), "Akku")

    fun setAnc(mode: Int, level: Int) =
        write(Setters.anc(mode, level)) { it.copy(anc = Anc(mode, level)) }

    private var lastOn: Anc? = null

    /** Off = ANC at strength 0; on again restores the mode used before. */
    fun setOff(off: Boolean) {
        val anc = _state.value.earbuds.anc
        if (off) {
            if (anc != null && !anc.off) lastOn = anc
            setAnc(Codes.ANC_ON, 0)
        } else {
            val back = lastOn ?: Anc(Codes.ANC_TRANSPARENT, 100)
            setAnc(back.mode, back.level)
        }
    }

    /** Transparenz -> ANC -> Sport -> Transparenz (from Aus: Transparenz); used by the tile and notification. */
    fun cycleAncMode() {
        val modes = Codes.ancModes.keys.toList()
        val anc = _state.value.earbuds.anc
        val next = if (anc == null || anc.off) 0 else (modes.indexOf(anc.mode) + 1) % modes.size
        setAnc(modes[next], 100)
    }

    /** The custom EQ is always sent with its levels, so choosing it restores the stored bass/treble. */
    fun setEq(preset: Int) {
        if (preset == Codes.EQ_CUSTOM) {
            val (b, t) = _state.value.earbuds.eqCustom ?: (0 to 0)
            setEqCustom(b, t)
        } else {
            write(Setters.eq(preset)) { it.copy(eqPreset = preset) }
        }
    }

    fun setEqCustom(bass: Int, treble: Int) =
        write(Setters.eqCustom(bass, treble)) { it.copy(eqPreset = Codes.EQ_CUSTOM, eqCustom = bass to treble) }

    fun setGesture(g: Gesture) = write(Setters.gesture(g)) { s ->
        s.copy(gestures = s.gestures.map { if (it.side == g.side && it.tap == g.tap) g else it })
    }

    /** No optimistic update: the earbuds report the new state via 0x0344/0x0346. */
    fun switchDevice(mac: String) {
        if (transport == null) return
        val (v2, payload) = Setters.switchDevice(mac)
        _state.update { it.copy(switching = mac) }
        sendFrame(v2, payload, "UI")
        scope.launch {
            delay(60_000)
            _state.update { s ->
                if (s.switching != mac) return@update s
                val name = s.earbuds.devices.firstOrNull { it.mac == mac }?.name ?: mac
                // Seen with a Windows laptop: the earbuds page it, it does not answer (connect from the laptop instead)
                s.copy(switching = null, error = "„$name“ hat die Verbindung nicht angenommen. Ist es in der Nähe und Bluetooth an? " +
                    "Notfalls am Gerät selbst verbinden.")
            }
        }
    }

    /** Colours are unique per device: taking one that is in use swaps the two. */
    fun setDeviceColor(mac: String, color: Int) {
        val devs = _state.value.earbuds.devices
        val old = devs.firstOrNull { it.mac == mac }?.color ?: return
        val updated = devs.map {
            when {
                it.mac == mac -> it.copy(color = color)
                it.color == color -> it.copy(color = old)
                else -> it
            }
        }
        write(Setters.deviceColors(updated)) { it.copy(devices = updated) }
    }

    fun removeDevice(mac: String) {
        write(Setters.removeDevice(mac)) { s -> s.copy(devices = s.devices.filter { it.mac != mac }) }
        scope.launch {
            delay(1_500)
            if (transport != null) sendFrame(0x0344, parseHex("001F"), "Entfernt")
        }
    }

    fun setWearDetect(on: Boolean) = write(Setters.wearDetect(on)) { it.copy(wearDetect = on) }

    fun resetMesh() = write(Setters.meshReset()) { it.copy(meshUnits = 0) }

    fun setMultipoint(on: Boolean) = write(Setters.multipoint(on)) { it.copy(multipoint = on) }

    fun setBatteryProtect(on: Boolean) = write(Setters.batteryProtect(on)) { it.copy(batteryProtect = on) }

    /** Confirmed writes get no state echo from the earbuds, so the UI updates optimistically. */
    private fun write(cmd: Pair<Int, ByteArray>, update: (EarbudState) -> EarbudState) {
        if (transport == null) return
        _state.update { it.copy(earbuds = update(it.earbuds)) }
        sendFrame(cmd.first, cmd.second, "UI")
    }

    fun disconnect(reason: String = "Getrennt.", byUser: Boolean = true) {
        if (byUser) {
            userDisconnected = true
            reconnectJob?.cancel()
        }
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
        scope.launch {
            try {
                t.send(frame)
                add(LogEntry(now(), true, frame.hex(), "%s → 0x%04X %s".format(label, v2, payload.hex())))
            } catch (e: IOException) {
                disconnect("Senden fehlgeschlagen: ${e.message}", byUser = false)
            }
        }
    }

    fun logText(): String = _state.value.log.joinToString("\n") {
        "${it.time} ${if (it.outgoing) ">" else "<"} ${it.hex}  | ${it.text}"
    }

    private fun note(text: String) = add(LogEntry(now(), false, "", text))

    // Capped: the connection may live for days in the background service
    private fun add(entry: LogEntry) = _state.update { it.copy(log = (it.log + entry).takeLast(500)) }

    private fun now() = LocalTime.now().format(timeFmt)

}
