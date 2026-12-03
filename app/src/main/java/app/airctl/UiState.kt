package app.airctl

import app.airctl.protocol.BleAdvert
import app.airctl.protocol.AutoRule
import app.airctl.protocol.CaseReading
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.EarbudState
import app.airctl.transport.LinkState

data class Device(val name: String, val address: String)

data class LogEntry(val time: String, val outgoing: Boolean, val hex: String, val text: String)

data class UiState(
    val hasPermission: Boolean = false,
    val devices: List<Device> = emptyList(),
    val selected: Device? = null,
    val link: LinkState = LinkState.Disconnected,
    // shortcut: error text is resolved when set, so it keeps the old language after a language switch until dismissed
    val error: String? = null,
    /** Settings sent but not yet read back, by GET number: what the user chose, see [wanted]. */
    val pending: Map<Int, (EarbudState) -> EarbudState> = emptyMap(),
    /** Bluetooth is switched off on the phone. */
    val bluetoothOff: Boolean = false,
    /** This phone's Bluetooth name, to mark it in the earbuds' device list. */
    val phoneName: String? = null,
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
    /** Last BLE advertisement of the selected earbuds (cleared 15 s after the last one, e.g. lid closed). */
    val advert: BleAdvert? = null,
) {
    /** Controls show the choice at once; a refused one falls back by itself because [earbuds] only holds confirmed values. */
    val wanted: EarbudState get() = pending.values.fold(earbuds) { e, change -> change(e) }
    /** What the battery views show: the control connection, else the BLE advertisement (lid open, no connection). */
    val shown: EarbudState get() = if (connected) earbuds else advert?.toState() ?: earbuds
    /** Battery values are current: connected, or an advertisement just arrived. */
    val live: Boolean get() = connected || advert != null

    /** The earbuds answered on the control connection (PRD: CONNECTED). */
    val connected get() = link == LinkState.Connected
    /** Connecting or waiting for the earbuds' first answer; connect actions are disabled. */
    val busy get() = link is LinkState.Connecting || link == LinkState.Checking
}
