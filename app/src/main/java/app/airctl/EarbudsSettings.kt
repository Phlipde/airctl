package app.airctl

import app.airctl.protocol.Anc
import app.airctl.protocol.Codes
import app.airctl.protocol.Commands
import app.airctl.protocol.Gesture
import app.airctl.protocol.Setters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/* Earbud and app settings of [Earbuds]: one write each, read back where a GET exists (Earbuds.write). */

fun Earbuds.setBackground(on: Boolean) {
    prefs.edit().putBoolean(Prefs.BACKGROUND, on).apply()
    _state.update { it.copy(background = on) }
}

fun Earbuds.setShowNotification(on: Boolean) {
    prefs.edit().putBoolean(Prefs.SHOW_NOTIFICATION, on).apply()
    _state.update { it.copy(showNotification = on) }
}

fun Earbuds.setEarbudColors(on: Boolean) {
    prefs.edit().putBoolean(Prefs.EARBUD_COLORS, on).apply()
    _state.update { it.copy(earbudColors = on) }
}

fun Earbuds.setBatterySaver(on: Boolean) {
    prefs.edit().putBoolean(Prefs.BATTERY_SAVER, on).apply()
    _state.update { it.copy(batterySaver = on) }
}

fun Earbuds.refreshBattery() = sendFrame(0x0303, Commands.unixTime(), "Akku")

/** On a mode change the earbuds keep their own stored strength (S25 2026-12-01), so then only the mode is checked. */
fun Earbuds.setAnc(mode: Int, level: Int) {
    val modeChange = _state.value.earbuds.anc?.mode != mode
    write(Setters.anc(mode, level)) { it.copy(anc = Anc(mode, if (modeChange) it.anc?.level ?: level else level)) }
}

/** Like [setAnc], but also sure to set the strength: the earbuds ignore it during a mode change, so it goes out again after. */
internal fun Earbuds.setAncExact(mode: Int, level: Int) {
    val modeChange = _state.value.earbuds.anc?.mode != mode
    setAnc(mode, level)
    if (modeChange && mode == Codes.ANC_ON) scope.launch {
        val now = withTimeoutOrNull(5_000) { _state.first { it.earbuds.anc?.mode == mode } }?.earbuds?.anc
        if (now != null && now.level != level) setAnc(mode, level)
    }
}

/** Off = ANC at strength 0; on again restores the mode used before. */
fun Earbuds.setOff(off: Boolean) {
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
fun Earbuds.cycleAncMode() {
    val modes = Codes.ancModes
    val anc = _state.value.earbuds.anc
    val next = if (anc == null || anc.off) 0 else (modes.indexOf(anc.mode) + 1) % modes.size
    setAnc(modes[next], 100)
}

/** The custom EQ is always sent with its levels, so choosing it restores the stored bass/treble. */
fun Earbuds.setEq(preset: Int) {
    if (preset == Codes.EQ_CUSTOM) {
        val (b, t) = _state.value.earbuds.eqCustom ?: (0 to 0)
        setEqCustom(b, t)
    } else {
        write(Setters.eq(preset)) { it.copy(eqPreset = preset) }
    }
}

fun Earbuds.setEqCustom(bass: Int, treble: Int) =
    write(Setters.eqCustom(bass, treble)) { it.copy(eqPreset = Codes.EQ_CUSTOM, eqCustom = bass to treble) }

fun Earbuds.setGesture(g: Gesture) = write(Setters.gesture(g)) { s ->
    s.copy(gestures = s.gestures.map { if (it.side == g.side && it.tap == g.tap) g else it })
}

fun Earbuds.setWearDetect(on: Boolean) = write(Setters.wearDetect(on)) { it.copy(wearDetect = on) }

fun Earbuds.resetMesh() = write(Setters.meshReset()) { it.copy(meshUnits = 0) }

fun Earbuds.setMultipoint(on: Boolean) = write(Setters.multipoint(on)) { it.copy(multipoint = on) }

fun Earbuds.setBatteryProtect(on: Boolean) = write(Setters.batteryProtect(on)) { it.copy(batteryProtect = on) }
