package app.airctl.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.airctl.R
import app.airctl.UiState
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.PairedDevice
import app.airctl.protocol.shownName

/**
 * Home: which devices the earbuds are connected to, and connecting another one. The order is kept while a switch
 * runs, so rows only change their status text and regroup once the earbuds report the result.
 */
@Composable
internal fun HomeDevicesCard(state: UiState, onConnect: (String) -> Unit, onManage: () -> Unit) = Card(Modifier.fillMaxWidth()) {
    val devices = state.earbuds.devices
    var order by remember { mutableStateOf(emptyList<String>()) }
    if (state.switching == null) order = devices.sortedByDescending { it.rank }.map { it.mac }
    Column(Modifier.padding(8.dp)) {
        Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Text(stringResource(R.string.device_ui_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(
                stringResource(R.string.home_devices_count, devices.count { it.isConnected }, devices.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SwitchHint(devices, state.deviceMeta, state.switching, Modifier.padding(top = 4.dp))
        }
        for (d in devices.sortedBy { order.indexOf(it.mac) }) DeviceRow(d, state, onConnect)
        TextButton(onClick = onManage, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.home_devices_manage))
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

@Composable
private fun DeviceRow(d: PairedDevice, state: UiState, onConnect: (String) -> Unit) {
    val active = d.isActive
    // 12 dp = the card's 20 dp corner minus its 8 dp padding
    Surface(color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, shape = RoundedCornerShape(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 8.dp, vertical = 8.dp)) {
            Icon(painterResource(deviceIcon(state.deviceMeta[d.mac]?.type)), contentDescription = null, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(d.shownName(state.deviceMeta), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (d.name == state.phoneName) Text(stringResource(R.string.home_devices_this) + " · ", style = MaterialTheme.typography.labelMedium)
                    DeviceStatus(d, state.switching, if (active) LocalContentColor.current else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // Gone instead of greyed out while a switch runs: the only action then is waiting
            if (!d.isConnected && state.switching == null && d.state != 0x02) {
                FilledTonalButton(onClick = { onConnect(d.mac) }, enabled = state.connected) { Text(stringResource(R.string.device_ui_connect)) }
            }
        }
    }
}

/** Colour of the case light for this device; colour alone says nothing to a screen reader, so it has a name. */
@Composable
internal fun CaseColorDot(color: Int) {
    val name = stringResource(R.string.device_ui_case_color, stringResource(ledColors[color]?.first ?: R.string.device_ui_led_unknown))
    Box(Modifier.size(10.dp).background(ledColors[color]?.second ?: Color.Gray, CircleShape).semantics { contentDescription = name })
}

/** state: 01 known, 02 connecting, 03 connected, bit 0x04 = active audio source (07). */
internal val PairedDevice.isConnected get() = state and 0x03 == 0x03
internal val PairedDevice.isActive get() = isConnected && state and 0x04 != 0
private val PairedDevice.rank get() = if (isActive) 2 else if (isConnected) 1 else 0

@StringRes
private fun deviceStatus(d: PairedDevice, switching: String?) = when {
    d.isActive -> R.string.device_ui_status_active
    d.isConnected -> R.string.device_ui_status_connected
    switching == d.mac || d.state == 0x02 -> R.string.device_ui_status_connecting
    else -> R.string.device_ui_status_paired
}

/** Status line of a device; crossfades on change and is announced by TalkBack (the switch takes seconds). */
@Composable
internal fun DeviceStatus(d: PairedDevice, switching: String?, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Crossfade(deviceStatus(d, switching), animationSpec = tween(150), label = "deviceStatus") { r ->
        Text(
            stringResource(r),
            style = MaterialTheme.typography.labelMedium,
            color = if (r == R.string.device_ui_status_connecting) MaterialTheme.colorScheme.primary else color,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/**
 * One line while a switch runs: the target, and when the earbuds already held two devices that one of them is
 * disconnected for it (seen on the S25: the count drops to 1 first, then the new device joins).
 */
@Composable
internal fun SwitchHint(devices: List<PairedDevice>, meta: Map<String, DeviceMeta>, switching: String?, modifier: Modifier = Modifier) {
    val target = devices.firstOrNull { it.mac == switching }
    // Taken when the switch starts (during it the earbuds already report one device less) and kept while fading out
    var shown by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    LaunchedEffect(switching) { if (target != null) shown = target.shownName(meta) to (devices.count { it.isConnected } >= 2) }
    AnimatedVisibility(
        target != null,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        exit = fadeOut(tween(150)) + shrinkVertically(tween(200)),
    ) {
        val (name, full) = shown ?: return@AnimatedVisibility
        Text(
            stringResource(if (full) R.string.multipoint_switching_drop else R.string.multipoint_switching, name),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
