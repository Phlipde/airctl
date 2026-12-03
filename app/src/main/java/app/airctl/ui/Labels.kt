package app.airctl.ui

import androidx.annotation.DrawableRes
import android.content.res.Resources
import app.airctl.R
import app.airctl.protocol.AgeUnit
import app.airctl.protocol.Anc
import app.airctl.protocol.AppConfig
import app.airctl.protocol.Battery
import app.airctl.protocol.BudStatus
import app.airctl.protocol.Codes
import app.airctl.protocol.DeviceType
import app.airctl.protocol.RuleAction
import app.airctl.protocol.Trigger
import app.airctl.protocol.age
import app.airctl.transport.LinkState

/*
 * Codes from the protocol layer to text. The protocol stays Android-free, so all wording lives here and in
 * strings_common.xml (values = English, values-de = German). Composables get Resources from LocalResources.current, services from their Context.
 */

/** "48 %" in German, "48%" in English. */
fun Resources.percent(n: Int): String = getString(R.string.percent, n)

fun Resources.onOff(on: Boolean): String = getString(if (on) R.string.on else R.string.off)

/** Left/right key as used by LowBattery and DischargeLog ("L"/"R"). */
fun Resources.side(key: String): String = getString(if (key == "L") R.string.side_left else R.string.side_right)

fun Resources.ancMode(mode: Int): String = when (mode) {
    Codes.ANC_TRANSPARENT -> getString(R.string.anc_transparent)
    Codes.ANC_ON -> getString(R.string.anc_on)
    Codes.ANC_AUTO -> getString(R.string.anc_auto)
    Codes.ANC_SPORT -> getString(R.string.anc_sport)
    else -> getString(R.string.anc_mode_unknown, mode)
}

/** Mode name; ANC at strength 0 is the stand-in for the missing off mode. */
fun Resources.ancLabel(a: Anc): String = if (a.off) getString(R.string.anc_off) else ancMode(a.mode)

/** ANC strength: the ends by name, values between as percent. */
fun Resources.ancLevel(level: Int): String = when (level) {
    0 -> getString(R.string.anc_min)
    100 -> getString(R.string.anc_max)
    else -> percent(level)
}

fun Resources.eqName(preset: Int): String = when (preset) {
    0x00 -> getString(R.string.eq_natural)
    0x09 -> getString(R.string.eq_bass)
    0x0A -> getString(R.string.eq_vocal)
    Codes.EQ_CUSTOM -> getString(R.string.eq_custom)
    else -> getString(R.string.eq_unknown, preset)
}

fun Resources.actionName(action: Int): String = when (action) {
    0x02 -> getString(R.string.action_play_pause)
    0x05 -> getString(R.string.action_previous)
    0x06 -> getString(R.string.action_next)
    0x03 -> getString(R.string.action_volume_up)
    0x04 -> getString(R.string.action_volume_down)
    0x07 -> getString(R.string.action_assistant)
    0x0D -> getString(R.string.action_switch_device)
    0x11 -> getString(R.string.action_transparent_anc)
    0x14 -> getString(R.string.action_anc_sport)
    0x10 -> getString(R.string.action_sport_transparent)
    0x13 -> getString(R.string.action_all_modes)
    0x01 -> getString(R.string.action_none)
    else -> getString(R.string.action_unknown, action)
}

/** Icon of a gesture's action; a switch between two modes shows the one named first. */
@DrawableRes
fun actionIcon(action: Int): Int = when (action) {
    0x02 -> R.drawable.ic_touch_play_pause
    0x05 -> R.drawable.ic_touch_previous
    0x06 -> R.drawable.ic_touch_next
    0x03 -> R.drawable.ic_touch_volume_up
    0x04 -> R.drawable.ic_touch_volume_down
    0x07 -> R.drawable.ic_touch_assistant
    0x0D -> R.drawable.ic_touch_devices
    0x11 -> R.drawable.ic_mode_transparent
    0x14 -> R.drawable.ic_mode_anc
    0x10 -> R.drawable.ic_mode_sport
    0x13 -> R.drawable.ic_touch_cycle
    0x01 -> R.drawable.ic_touch_off
    else -> R.drawable.ic_touch_touch
}

fun Resources.budStatus(s: BudStatus): String = getString(
    when { s.inEar -> R.string.bud_in_ear; s.inCase -> R.string.bud_in_case; else -> R.string.bud_out }
)

/** Where a bud is and what its battery does there, for the home page. */
fun Resources.budInfo(s: BudStatus?, b: Battery?): String = when {
    s == null -> ""
    s.inEar -> getString(R.string.home_bud_in_ear)
    !s.inCase -> getString(R.string.home_bud_out)
    b?.percent == 100 -> getString(R.string.home_bud_full)
    b?.charging == true -> getString(R.string.home_bud_charging)
    else -> getString(R.string.home_bud_in_case)
}

/** Short status line under the device name; stays visible after the error card is dismissed. */
fun Resources.linkLabel(s: LinkState): String = when (s) {
    LinkState.Disconnected -> getString(R.string.link_disconnected)
    is LinkState.Connecting -> if (s.attempt > 1) getString(R.string.link_connecting_attempt, s.attempt) else getString(R.string.link_connecting)
    LinkState.Checking -> getString(R.string.link_checking)
    LinkState.Connected -> getString(R.string.link_connected)
    is LinkState.Failed -> getString(R.string.link_failed)
}

/** "just now", "5 min ago", "2 h ago", "3 days ago". */
fun Resources.ageText(at: Long, now: Long): String = age(at, now).let { (unit, n) ->
    when (unit) {
        AgeUnit.Now -> getString(R.string.age_now)
        AgeUnit.Minutes -> getString(R.string.age_minutes, n)
        AgeUnit.Hours -> getString(R.string.age_hours, n)
        AgeUnit.Days -> getQuantityString(R.plurals.age_days, n.toInt(), n)
    }
}

fun Resources.ruleTrigger(t: Trigger): String = when (t) {
    Trigger.OnConnect -> getString(R.string.rule_on_connect)
    is Trigger.BatteryAtMost -> getString(R.string.rule_battery_at_most, t.percent)
}

fun Resources.ruleAction(a: RuleAction): String = when (a) {
    is RuleAction.SetAnc -> ancLabel(Anc(a.mode, a.level))
    is RuleAction.SetEq -> getString(R.string.rule_set_eq, eqName(a.preset))
}

fun Resources.ruleLabel(t: Trigger, a: RuleAction): String = getString(R.string.rule_label, ruleTrigger(t), ruleAction(a))

fun Resources.deviceType(t: DeviceType): String = getString(
    when (t) {
        DeviceType.Phone -> R.string.device_phone
        DeviceType.Tablet -> R.string.device_tablet
        DeviceType.Laptop -> R.string.device_laptop
        DeviceType.Desktop -> R.string.device_desktop
        DeviceType.Other -> R.string.device_other
    }
)

/** Lines for the import preview. */
fun Resources.configSummary(c: AppConfig): List<String> = buildList {
    if (c.background != null || c.notification != null || c.batterySaver != null) add(getString(R.string.config_app_switches))
    if (c.devices.isNotEmpty()) add(getQuantityString(R.plurals.config_devices, c.devices.size, c.devices.size))
    c.anc?.let { add(getString(R.string.config_anc, ancLabel(it) + if (it.mode == Codes.ANC_ON && !it.off) " " + percent(it.level) else "")) }
    c.eqPreset?.let { add(getString(R.string.config_eq, eqName(it))) }
    if (c.gestures.isNotEmpty()) add(getQuantityString(R.plurals.config_gestures, c.gestures.size, c.gestures.size))
    c.wearDetect?.let { add(getString(R.string.config_wear_detect, onOff(it))) }
    c.batteryProtect?.let { add(getString(R.string.config_battery_protect, onOff(it))) }
    if (c.batteryLog.isNotEmpty() || c.discharges.isNotEmpty()) add(getString(R.string.config_history, c.batteryLog.size, c.discharges.size))
}
