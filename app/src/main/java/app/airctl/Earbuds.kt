package app.airctl

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import app.airctl.protocol.Anc
import app.airctl.protocol.AutoRule
import app.airctl.protocol.Battery
import app.airctl.protocol.BleAdvert
import app.airctl.protocol.CaseReading
import app.airctl.protocol.Codes
import app.airctl.protocol.Command
import app.airctl.protocol.Decoder
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.EarbudState
import app.airctl.protocol.FrameParser
import app.airctl.protocol.Gaia
import app.airctl.protocol.Packet
import app.airctl.protocol.Setters
import app.airctl.protocol.hex
import app.airctl.protocol.parseHex
import app.airctl.transport.BleScanner
import app.airctl.transport.Link
import app.airctl.transport.LinkState
import app.airctl.transport.ReplayTransport
import app.airctl.transport.RfcommTransport
import java.io.File
import java.io.IOException
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val FAKE_FRAME = "app.airctl.FAKE_FRAME"

/** One RFCOMM connection for the whole app: activity, service, tile and widget all share it. */
@SuppressLint("MissingPermission") // every Bluetooth call is behind the permission check in refresh()
class Earbuds(internal val app: Application) {
    internal val _state = MutableStateFlow(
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

    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter

    /** Debug build on the emulator (no earbuds there): play back frames recorded on a phone (assets/recording.txt). */
    internal val demo = BuildConfig.DEBUG && Build.HARDWARE == "ranchu"
    /** Debug build on a phone: every received frame of the current connection, pulled with `adb run-as`. */
    private val recording = File(app.filesDir, "recording.txt").takeIf { BuildConfig.DEBUG && !demo }
    internal val prefs = Prefs.of(app)
    private var autoConnectTried = false
    private val scanner = BleScanner(adapter, ::onAdvert, log = ::note)
    private var advertTimeout: Job? = null
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
    /** Mode before "off" (ANC 0), restored by setOff(false). */
    internal var lastOn: Anc? = null
    internal var connectRulesPending = false
    internal var firedRules = emptySet<Int>()

    internal val link = Link(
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
        // Emulator (debug) has no BLE: inject an advertisement for UI tests,
        // adb shell am broadcast -a app.airctl.FAKE_ADVERT --es hex "06 BC 00 00 00 00 B7 50 28"
        // ... or an earbud frame (the recording does not answer writes), e.g. preset Bass:
        // adb shell am broadcast -a app.airctl.FAKE_FRAME --es hex "'FF 03 00 05 03 4B 31 04 09 00 00 00 00'"
        if (demo) ContextCompat.registerReceiver(app, object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val bytes = i.getStringExtra("hex")?.let { runCatching { parseHex(it) }.getOrNull() } ?: return
                if (i.action == FAKE_FRAME) FrameParser().feed(bytes).forEach(::onPacket)
                else BleAdvert.parse(bytes)?.let(::onAdvert)
            }
        }, IntentFilter("app.airctl.FAKE_ADVERT").apply { addAction(FAKE_FRAME) }, ContextCompat.RECEIVER_EXPORTED)
    }

    private fun failText(e: Exception) = when (e) {
        is SecurityException -> app.getString(R.string.err_bt_permission)
        else -> app.getString(R.string.err_connect_failed, e.message)
    }

    fun hasPermission() = demo ||
        ContextCompat.checkSelfPermission(app, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    fun refresh() {
        val granted = hasPermission()
        val error = when {
            !granted || demo -> null
            adapter == null -> app.getString(R.string.err_no_bluetooth)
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
                bluetoothOff = !demo && adapter?.isEnabled == false,
                phoneName = if (granted && !demo) adapter?.name else null,
                devices = devices,
                selected = selected,
                error = error ?: s.error,
            )
        }
        // Connect once on start; later reconnects come from link drops or the earbuds reappearing. Only with audio on this
        // phone: our socket alone opens the Bluetooth link without audio, and the earbuds then do not add it (S25, 2026-12-04)
        val s = _state.value
        if (!autoConnectTried && s.selected != null && s.link == LinkState.Disconnected && (demo || (granted && audioConnected()))) {
            autoConnectTried = true
            connect()
        }
    }

    /** shortcut: true for any Bluetooth audio device; ask the A2DP profile proxy if a second one gets in the way. */
    @SuppressLint("MissingPermission") // callers check it
    private fun audioConnected() = adapter?.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED

    /** Called when Android reports a Bluetooth link to [address] (earbuds taken out of the case). */
    fun onLinkUp(address: String) {
        refresh()
        if (address != _state.value.selected?.address) return
        // The audio profiles come up first; give the earbuds a moment before opening RFCOMM
        if (canConnect() && !_state.value.busy) link.reconnect(listOf(2_000L, 5_000L, 10_000L), force = true)
    }

    /** Used by the service: connect now, retrying while the earbuds' link settles. */
    fun ensureConnected() {
        refresh()
        // Not while an attempt runs: on app start the activity has just started one, restarting it showed as
        // connect → disconnect → connect (attempt 2)
        if (!_state.value.connected && !_state.value.busy && canConnect()) link.reconnect(listOf(300L, 3_000L, 8_000L, 15_000L), force = true)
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

    /** BLE advertisements (battery + lid without a connection) while the app is visible, like the official app. */
    fun startScan() {
        if (demo) return
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) scanner.start()
        else note("BLE-Scan: keine Berechtigung")
    }

    fun stopScan() {
        scanner.stop()
        advertTimeout?.cancel()
        _state.update { it.copy(advert = null) }
    }

    private fun onAdvert(a: BleAdvert) {
        val address = _state.value.selected?.address ?: return
        // Other Libratone devices: their raw payload is in the log already (BleScanner), nothing more to do
        if (!a.matches(address)) return
        if (_state.value.advert != a) note("BLE: L ${a.left?.percent} R ${a.right?.percent} Case ${a.case?.percent} Deckel ${a.caseOpen}")
        _state.update { it.copy(advert = a) }
        // Unlike the control connection's copy, this case value is current even with both buds out
        a.case?.let(::saveCaseReading)
        advertTimeout?.cancel()
        advertTimeout = scope.launch {
            delay(15_000)
            _state.update { it.copy(advert = null) }
        }
    }

    /** Stores a current case value; advertisements repeat several times a second, so only changes or once a minute. */
    private fun saveCaseReading(b: Battery) {
        val now = System.currentTimeMillis()
        val old = _state.value.caseReading
        if (old != null && old.battery == b && now - old.at < 60_000) return
        val reading = CaseReading(b, now)
        prefs.edit().putString(Prefs.CASE, reading.encode()).apply()
        _state.update { it.copy(caseReading = reading) }
    }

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
        _state.update { it.copy(earbuds = EarbudState(), error = null, pending = emptyMap()) }
        recording?.writeText("")
        connectRulesPending = true
        // Battery, ANC and firmware arrive unasked right after connecting; the rest must be read
        for ((v2, payload) in listOf(0x0184 to "", 0x0305 to "", 0x01A1 to "", 0x01A6 to "", 0x033B to "", 0x0344 to "001F", 0x0362 to "", 0x0188 to "", 0x035F to "", 0x0302 to "")) {
            sendFrame(v2, parseHex(payload), "Start")
        }
    }

    private fun onPacket(p: Packet) {
        _state.update { it.copy(earbuds = it.earbuds.apply(p), pending = it.pending - p.v2) }
        val e = _state.value.earbuds
        readBacks.remove(p.v2)?.let { (job, expect) ->
            job.cancel()
            // The earbuds ack values they ignore; only the read-back shows whether the value stuck. A mode change can
            // still report the old value 200 ms later (S25 2026-12-01: ANC read back one step behind), so ask once more
            if (expect(e).forCompare() != e.forCompare()) {
                if (retried.add(p.v2)) awaitReadBack(p.v2, expect, 1_000)
                else if (!resend(p.v2, expect)) _state.update { it.copy(error = app.getString(R.string.err_not_applied)) }
            } else { retried.remove(p.v2); resent.remove(p.v2) }
        }
        runRules(e)
        val case = e.case
        // Only a value seen with a bud in the case (or a lid event) is current; the rest is the earbuds' old copy
        if (case != null && CaseReading.isCaseFrame(p.v2) && (e.caseLive || p.v2 != 0x0303)) saveCaseReading(case)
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

    /** Pending read-backs by GET number; a newer write of the same setting replaces the older wait. */
    private val readBacks = ConcurrentHashMap<Int, Pair<Job, (EarbudState) -> EarbudState>>()

    /** Earbuds report their own strength outside ANC (Transparenz 0, Auto 100), so only the mode counts there. */
    private fun EarbudState.forCompare() = copy(anc = anc?.let { if (it.mode == Codes.ANC_ON) it else it.copy(level = 0) })

    /**
     * Earbuds ack even values they ignore, so a setting with a known GET is pending until read back ([UiState.wanted]
     * shows it meanwhile); writes without a GET are taken as done.
     */
    internal fun write(cmd: Pair<Int, ByteArray>, update: (EarbudState) -> EarbudState) {
        if (!link.isOpen) return
        val back = Setters.readBack(cmd.first)
        if (back == null) {
            _state.update { it.copy(earbuds = update(it.earbuds)) }
            sendFrame(cmd.first, cmd.second, "UI")
            return
        }
        sendFrame(cmd.first, cmd.second, "UI")
        retried.remove(back)
        resent.remove(back)
        sent[back] = cmd
        awaitReadBack(back, update, 200)
    }

    /** Read-backs that already got their one second chance. */
    private val retried = ConcurrentHashMap.newKeySet<Int>()

    /** Last command per read-back, and the ones already sent a second time. */
    private val sent = ConcurrentHashMap<Int, Pair<Int, ByteArray>>()
    private val resent = ConcurrentHashMap.newKeySet<Int>()

    /** Sends a refused or unanswered command once more (user wish 2026-12-07); false when that was done already. */
    private fun resend(back: Int, expect: (EarbudState) -> EarbudState): Boolean {
        val cmd = sent[back] ?: return false
        if (!link.isOpen || !resent.add(back)) return false
        sendFrame(cmd.first, cmd.second, "Erneut")
        awaitReadBack(back, expect, 200)
        return true
    }

    private fun awaitReadBack(back: Int, expect: (EarbudState) -> EarbudState, after: Long) {
        readBacks.remove(back)?.first?.cancel()
        _state.update { it.copy(pending = it.pending + (back to expect)) }
        readBacks[back] = scope.launch {
            delay(after)
            sendFrame(back, ByteArray(0), "Zurücklesen")
            delay(3_000)
            readBacks.remove(back)
            retried.remove(back)
            if (resend(back, expect)) return@launch
            _state.update {
                it.copy(pending = it.pending - back, error = if (link.isOpen) app.getString(R.string.err_not_confirmed) else it.error)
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
            _state.update { it.copy(error = app.getString(R.string.err_raw_format)) }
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

    internal fun sendFrame(v2: Int, payload: ByteArray, label: String) {
        if (Gaia.isBlocked(v2)) {
            _state.update { it.copy(error = app.getString(R.string.err_blocked, v2)) }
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

    internal fun note(text: String) = add(LogEntry(now(), false, "", text))

    // Capped: the connection may live for days in the background service
    private fun add(entry: LogEntry) = _state.update { it.copy(log = (it.log + entry).takeLast(500)) }

    private fun now() = LocalTime.now().format(timeFmt)

}
