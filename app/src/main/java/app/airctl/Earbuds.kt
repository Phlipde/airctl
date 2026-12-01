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
import app.airctl.protocol.AppConfig
import app.airctl.protocol.AutoRule
import app.airctl.protocol.RuleAction
import app.airctl.protocol.Command
import app.airctl.protocol.CaseReading
import app.airctl.protocol.Codes
import app.airctl.protocol.Commands
import app.airctl.protocol.Decoder
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gaia
import app.airctl.protocol.Gesture
import app.airctl.protocol.Packet
import app.airctl.protocol.Setters
import app.airctl.protocol.hex
import app.airctl.protocol.parseHex
import app.airctl.transport.Link
import app.airctl.transport.LinkState
import app.airctl.transport.RfcommTransport
import app.airctl.transport.ReplayTransport
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import java.util.concurrent.ConcurrentHashMap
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
    val link: LinkState = LinkState.Disconnected,
    val error: String? = null,
    /** GET numbers of settings sent but not yet read back. */
    val applying: Set<Int> = emptySet(),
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
    /** Last case battery value taken with a bud in the case (kept across connections). */
    val caseReading: CaseReading? = null,
    /** Local alias/type per device MAC (never sent to the earbuds). */
    val deviceMeta: Map<String, DeviceMeta> = emptyMap(),
    /** Automatic profiles and the last one that ran (shown on the card, so nothing happens unseen). */
    val rules: List<AutoRule> = emptyList(),
    val lastRule: String? = null,
    /** Theme from the earbuds' colour (MaterialKolor) instead of the wallpaper. */
    val earbudColors: Boolean = false,
) {
    /** The earbuds answered on the control connection (PRD: CONNECTED). */
    val connected get() = link == LinkState.Connected
    /** Connecting or waiting for the earbuds' first answer; connect actions are disabled. */
    val busy get() = link is LinkState.Connecting || link == LinkState.Checking
}

/** One RFCOMM connection for the whole app: activity, service, tile and widget all share it. */
@SuppressLint("MissingPermission") // every Bluetooth call is behind the permission check in refresh()
class Earbuds(private val app: Application) {
    private val _state = MutableStateFlow(
        UiState(
            background = Prefs.of(app).getBoolean(Prefs.BACKGROUND, false),
            showNotification = Prefs.of(app).getBoolean(Prefs.SHOW_NOTIFICATION, false),
            batterySaver = Prefs.of(app).getBoolean(Prefs.BATTERY_SAVER, true),
            caseReading = CaseReading.decode(Prefs.of(app).getString(Prefs.CASE, null)),
            deviceMeta = DeviceMeta.decode(Prefs.of(app).getString(Prefs.DEVICE_META, null)),
            rules = AutoRule.decodeAll(Prefs.of(app).getString(Prefs.RULES, null)),
            earbudColors = Prefs.of(app).getBoolean(Prefs.EARBUD_COLORS, false),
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
    private var autoConnectTried = false
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    private val link = Link(
        scope,
        open = {
            if (demo) ReplayTransport(app.assets.open("recording.txt").bufferedReader().readLines())
            else RfcommTransport(adapter!!.getRemoteDevice(_state.value.selected!!.address))
        },
        onOpen = ::onOpen,
        onPacket = ::onPacket,
        onTick = { if (!_state.value.batterySaver) refreshBattery() },
        log = ::note,
    )

    init {
        scope.launch {
            link.state.collect { ls ->
                _state.update { it.copy(link = ls, error = (ls as? LinkState.Failed)?.let { f -> failText(f.error) } ?: it.error) }
            }
        }
    }

    private fun failText(e: Exception) = when (e) {
        is SecurityException -> "Bluetooth-Berechtigung fehlt."
        else -> "Verbindung fehlgeschlagen. Ist die Libratone-App noch aktiv? " +
            "Bitte unter Einstellungen → Apps → Libratone „Beenden erzwingen“ und erneut versuchen. " +
            "Sind die Earbuds verbunden (aus dem Case genommen)?\n(${e.message})"
    }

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
        if (!autoConnectTried && s.selected != null && s.link == LinkState.Disconnected) {
            autoConnectTried = true
            connect()
        }
    }

    /** Called when Android reports a Bluetooth link to [address] (earbuds taken out of the case). */
    fun onLinkUp(address: String) {
        refresh()
        if (address != _state.value.selected?.address) return
        // The audio profiles come up first; give the earbuds a moment before opening RFCOMM
        if (canConnect()) link.reconnect(listOf(2_000L, 5_000L, 10_000L), force = true)
    }

    /** Used by the service: connect now, retrying while the earbuds' link settles. */
    fun ensureConnected() {
        refresh()
        if (!_state.value.connected && canConnect()) link.reconnect(listOf(300L, 3_000L, 8_000L, 15_000L), force = true)
    }

    fun setBackground(on: Boolean) {
        prefs.edit().putBoolean(Prefs.BACKGROUND, on).apply()
        _state.update { it.copy(background = on) }
    }

    fun setShowNotification(on: Boolean) {
        prefs.edit().putBoolean(Prefs.SHOW_NOTIFICATION, on).apply()
        _state.update { it.copy(showNotification = on) }
    }

    fun setEarbudColors(on: Boolean) {
        prefs.edit().putBoolean(Prefs.EARBUD_COLORS, on).apply()
        _state.update { it.copy(earbudColors = on) }
    }

    fun setBatterySaver(on: Boolean) {
        prefs.edit().putBoolean(Prefs.BATTERY_SAVER, on).apply()
        _state.update { it.copy(batterySaver = on) }
    }

    fun onLinkDown(address: String) {
        if (address != _state.value.selected?.address) return
        if (link.isOpen) note("Earbuds getrennt.")
        link.disconnect(byUser = false)
    }

    fun select(device: Device) = _state.update { it.copy(selected = device, error = null) }

    fun setWritesEnabled(enabled: Boolean) = _state.update { it.copy(writesEnabled = enabled) }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun clearLog() = _state.update { it.copy(log = emptyList()) }

    fun connect() {
        if (!canConnect()) return
        _state.update { it.copy(error = null) }
        link.connect()
    }

    private fun canConnect() = _state.value.selected != null && (demo || adapter != null) && hasPermission()

    /** Socket open: fresh state, then the reads the earbuds do not send by themselves. */
    private fun onOpen() {
        val device = _state.value.selected ?: return
        prefs.edit().putString(Prefs.ADDRESS, device.address).apply()
        note("Verbunden mit ${device.name}")
        _state.update { it.copy(earbuds = EarbudState(), error = null, applying = emptySet()) }
        recording?.writeText("")
        connectRulesPending = true
        // Battery, ANC and firmware arrive unasked right after connecting; the rest must be read
        for ((v2, payload) in listOf(0x0184 to "", 0x0305 to "", 0x01A1 to "", 0x01A6 to "", 0x033B to "", 0x0344 to "001F", 0x0362 to "", 0x0188 to "", 0x035F to "", 0x0302 to "")) {
            sendFrame(v2, parseHex(payload), "Start")
        }
    }

    private fun onPacket(p: Packet) {
        _state.update { it.copy(earbuds = it.earbuds.apply(p), applying = it.applying - p.v2) }
        val e = _state.value.earbuds
        readBacks.remove(p.v2)?.let { (job, expect) ->
            job.cancel()
            // The earbuds ack values they ignore; only the read-back shows whether the value stuck. A mode change can
            // still report the old value 200 ms later (S25 2026-12-01: ANC read back one step behind), so ask once more
            if (expect(e).forCompare() != e.forCompare()) {
                if (retried.add(p.v2)) awaitReadBack(p.v2, expect, 1_000)
                else _state.update { it.copy(error = "Die Earbuds haben den Wert nicht übernommen.") }
            } else retried.remove(p.v2)
        }
        runRules(e)
        val case = e.case
        // Only a value seen with a bud in the case (or a lid event) is current; the rest is the earbuds' old copy
        if (case != null && CaseReading.isCaseFrame(p.v2) && (e.caseLive || p.v2 != 0x0303)) {
            val reading = CaseReading(case, System.currentTimeMillis())
            prefs.edit().putString(Prefs.CASE, reading.encode()).apply()
            _state.update { it.copy(caseReading = reading) }
        }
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

    fun refreshBattery() = sendFrame(0x0303, Commands.unixTime(), "Akku")

    /** On a mode change the earbuds keep their own stored strength (S25 2026-12-01), so then only the mode is checked. */
    fun setAnc(mode: Int, level: Int) {
        val modeChange = _state.value.earbuds.anc?.mode != mode
        write(Setters.anc(mode, level)) { it.copy(anc = Anc(mode, if (modeChange) it.anc?.level ?: level else level)) }
    }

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
        if (!link.isOpen) return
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

    fun setRules(rules: List<AutoRule>) {
        prefs.edit().putString(Prefs.RULES, AutoRule.encodeAll(rules)).apply()
        firedRules = emptySet()
        _state.update { it.copy(rules = rules) }
    }

    private var connectRulesPending = false
    private var firedRules = emptySet<Int>()

    /** Connect rules wait until mode and preset are known, so they only send what differs. */
    private fun runRules(e: EarbudState) {
        val rules = _state.value.rules
        if (rules.isEmpty()) return
        val justConnected = connectRulesPending && e.anc != null && e.eqPreset != null
        if (justConnected) connectRulesPending = false
        val (due, fired) = AutoRule.due(rules, justConnected, e.left, e.right, firedRules)
        firedRules = fired
        for (r in due) {
            when (val a = r.action) {
                is RuleAction.SetAnc -> if (e.anc?.let { it.mode == a.mode && (a.mode != Codes.ANC_ON || it.level == a.level) } != true) setAnc(a.mode, a.level)
                is RuleAction.SetEq -> if (e.eqPreset != a.preset && (e.eqPresets.isEmpty() || a.preset in e.eqPresets)) setEq(a.preset)
            }
            note("Regel: ${r.label}")
            _state.update { it.copy(lastRule = "${r.label} · ${java.time.LocalTime.now().withNano(0).withSecond(0)}") }
        }
    }

    fun setDeviceMeta(mac: String, meta: DeviceMeta) = saveMeta(_state.value.deviceMeta + (mac to meta))

    private fun saveMeta(all: Map<String, DeviceMeta>) {
        prefs.edit().putString(Prefs.DEVICE_META, DeviceMeta.encode(all)).apply()
        _state.update { it.copy(deviceMeta = all) }
    }

    fun exportConfig() = _state.value.let { s ->
        AppConfig(
            s.background, s.showNotification, s.batterySaver, s.deviceMeta,
            s.earbuds.anc, s.earbuds.eqPreset, s.earbuds.gestures, s.earbuds.wearDetect, s.earbuds.batteryProtect,
        )
    }

    /**
     * Applies saver switch, device names and, when connected, the earbud settings (only values these earbuds offer;
     * the unreliable custom EQ is skipped). Background/notification need the activity (service, permission).
     */
    fun importConfig(c: AppConfig) {
        c.batterySaver?.let(::setBatterySaver)
        if (c.devices.isNotEmpty()) saveMeta(_state.value.deviceMeta + c.devices)
        if (!_state.value.connected) return
        val e = _state.value.earbuds
        c.anc?.takeIf { it != e.anc && it.mode in Codes.ancModes }?.let { setAnc(it.mode, it.level) }
        c.eqPreset?.takeIf { it != e.eqPreset && it != Codes.EQ_CUSTOM && (e.eqPresets.isEmpty() || it in e.eqPresets) }?.let(::setEq)
        c.gestures.filter { it !in e.gestures && it.action in Codes.actionsFor(e.gestureCaps[it.side to it.tap]) }.forEach(::setGesture)
        c.wearDetect?.takeIf { e.wearDetect != null && it != e.wearDetect }?.let(::setWearDetect)
        c.batteryProtect?.takeIf { e.batteryProtect != null && it != e.batteryProtect }?.let(::setBatteryProtect)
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
            if (link.isOpen) sendFrame(0x0344, parseHex("001F"), "Entfernt")
        }
    }

    fun setWearDetect(on: Boolean) = write(Setters.wearDetect(on)) { it.copy(wearDetect = on) }

    fun resetMesh() = write(Setters.meshReset()) { it.copy(meshUnits = 0) }

    fun setMultipoint(on: Boolean) = write(Setters.multipoint(on)) { it.copy(multipoint = on) }

    fun setBatteryProtect(on: Boolean) = write(Setters.batteryProtect(on)) { it.copy(batteryProtect = on) }

    /** Pending read-backs by GET number; a newer write of the same setting replaces the older wait. */
    private val readBacks = ConcurrentHashMap<Int, Pair<Job, (EarbudState) -> EarbudState>>()

    /** Earbuds report their own strength outside ANC (Transparenz 0, Auto 100), so only the mode counts there. */
    private fun EarbudState.forCompare() = copy(anc = anc?.let { if (it.mode == Codes.ANC_ON) it else it.copy(level = 0) })

    /**
     * Earbuds ack even values they ignore, so a setting with a known GET is shown only once read back
     * ("Wird angewendet" meanwhile); [update] is the optimistic fallback for writes without one.
     */
    private fun write(cmd: Pair<Int, ByteArray>, update: (EarbudState) -> EarbudState) {
        if (!link.isOpen) return
        val back = Setters.readBack(cmd.first)
        if (back == null) {
            _state.update { it.copy(earbuds = update(it.earbuds)) }
            sendFrame(cmd.first, cmd.second, "UI")
            return
        }
        _state.update { it.copy(applying = it.applying + back) }
        sendFrame(cmd.first, cmd.second, "UI")
        retried.remove(back)
        awaitReadBack(back, update, 200)
    }

    /** Read-backs that already got their one second chance. */
    private val retried = ConcurrentHashMap.newKeySet<Int>()

    private fun awaitReadBack(back: Int, expect: (EarbudState) -> EarbudState, after: Long) {
        readBacks.remove(back)?.first?.cancel()
        _state.update { it.copy(applying = it.applying + back) }
        readBacks[back] = scope.launch {
            delay(after)
            sendFrame(back, ByteArray(0), "Zurücklesen")
            delay(3_000)
            readBacks.remove(back)
            retried.remove(back)
            _state.update {
                it.copy(applying = it.applying - back, error = if (link.isOpen) "Die Earbuds haben die Änderung nicht bestätigt." else it.error)
            }
        } to expect
    }

    fun disconnect(reason: String = "Getrennt.", byUser: Boolean = true) {
        link.disconnect(byUser)
        note(reason)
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
        if (!link.isOpen) return
        val frame = Gaia.encode(v2, payload)
        scope.launch {
            try {
                if (link.send(frame)) add(LogEntry(now(), true, frame.hex(), "%s → 0x%04X %s".format(label, v2, payload.hex())))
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
