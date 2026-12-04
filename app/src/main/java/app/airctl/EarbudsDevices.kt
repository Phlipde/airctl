package app.airctl

import app.airctl.protocol.AppConfig
import app.airctl.protocol.AutoRule
import app.airctl.protocol.Codes
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.EarbudState
import app.airctl.protocol.RuleAction
import app.airctl.protocol.Setters
import app.airctl.protocol.parseHex
import app.airctl.protocol.shownName
import app.airctl.ui.ruleLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/* Paired devices, automatic rules and settings export/import of [Earbuds]. */

/** No optimistic update: the earbuds report the new state via 0x0344/0x0346. */
fun Earbuds.switchDevice(mac: String) {
    if (!link.isOpen) return
    val (v2, payload) = Setters.switchDevice(mac)
    _state.update { it.copy(switching = mac) }
    sendFrame(v2, payload, "UI")
    scope.launch {
        delay(60_000)
        _state.update { s ->
            if (s.switching != mac) return@update s
            // The name the user gave it in this app, as in the device list
            val name = s.earbuds.devices.firstOrNull { it.mac == mac }?.shownName(s.deviceMeta) ?: mac
            // Seen with a Windows laptop: the earbuds page it, it does not answer (connect from the laptop instead)
            s.copy(switching = null, error = app.getString(R.string.err_switch_refused, name))
        }
    }
}

fun Earbuds.setRules(rules: List<AutoRule>) {
    prefs.edit().putString(Prefs.RULES, AutoRule.encodeAll(rules)).apply()
    firedRules = emptySet()
    _state.update { it.copy(rules = rules) }
}

/** Connect rules wait until mode and preset are known, so they only send what differs. */
internal fun Earbuds.runRules(e: EarbudState) {
    val rules = _state.value.rules
    if (rules.isEmpty()) return
    val justConnected = connectRulesPending && e.anc != null && e.eqPreset != null
    if (justConnected) connectRulesPending = false
    val (due, fired) = AutoRule.due(rules, justConnected, e.left, e.right, firedRules)
    firedRules = fired
    for (r in due) {
        when (val a = r.action) {
            is RuleAction.SetAnc -> if (e.anc?.let { it.mode == a.mode && (a.mode != Codes.ANC_ON || it.level == a.level) } != true) setAncExact(a.mode, a.level)
            is RuleAction.SetEq -> if (e.eqPreset != a.preset && (e.eqPresets.isEmpty() || a.preset in e.eqPresets)) setEq(a.preset)
        }
        note("Regel: ${app.resources.ruleLabel(r.trigger, r.action)}")
        _state.update { it.copy(lastRule = "${app.resources.ruleLabel(r.trigger, r.action)} · ${java.time.LocalTime.now().withNano(0).withSecond(0)}") }
    }
}

fun Earbuds.setDeviceMeta(mac: String, meta: DeviceMeta) = saveMeta(_state.value.deviceMeta + (mac to meta))

internal fun Earbuds.saveMeta(all: Map<String, DeviceMeta>) {
    prefs.edit().putString(Prefs.DEVICE_META, DeviceMeta.encode(all)).apply()
    _state.update { it.copy(deviceMeta = all) }
}

fun Earbuds.exportConfig() = _state.value.let { s ->
    AppConfig(
        s.background, s.showNotification, s.batterySaver, s.deviceMeta,
        s.earbuds.anc, s.earbuds.eqPreset, s.earbuds.gestures, s.earbuds.wearDetect, s.earbuds.batteryProtect,
    )
}

/**
 * Applies saver switch, device names and, when connected, the earbud settings (only values these earbuds offer;
 * the unreliable custom EQ is skipped). Background/notification need the activity (service, permission).
 */
fun Earbuds.importConfig(c: AppConfig) {
    c.batterySaver?.let(::setBatterySaver)
    if (c.devices.isNotEmpty()) saveMeta(_state.value.deviceMeta + c.devices)
    if (!_state.value.connected) return
    val e = _state.value.earbuds
    c.anc?.takeIf { it != e.anc && it.mode in Codes.ancModes }?.let { setAncExact(it.mode, it.level) }
    c.eqPreset?.takeIf { it != e.eqPreset && it != Codes.EQ_CUSTOM && (e.eqPresets.isEmpty() || it in e.eqPresets) }?.let(::setEq)
    c.gestures.filter { it !in e.gestures && it.action in Codes.actionsFor(e.gestureCaps[it.side to it.tap]) }.forEach(::setGesture)
    c.wearDetect?.takeIf { e.wearDetect != null && it != e.wearDetect }?.let(::setWearDetect)
    c.batteryProtect?.takeIf { e.batteryProtect != null && it != e.batteryProtect }?.let(::setBatteryProtect)
}

/** Colours are unique per device: taking one that is in use swaps the two. */
fun Earbuds.setDeviceColor(mac: String, color: Int) {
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

fun Earbuds.removeDevice(mac: String) {
    write(Setters.removeDevice(mac)) { s -> s.copy(devices = s.devices.filter { it.mac != mac }) }
    scope.launch {
        delay(1_500)
        if (link.isOpen) sendFrame(0x0344, parseHex("001F"), "Entfernt")
    }
}
