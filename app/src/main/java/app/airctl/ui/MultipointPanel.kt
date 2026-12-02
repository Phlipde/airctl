package app.airctl.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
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
 * Multipoint on the overview (PRD SCR-OV-03), shown in full on the page instead of a sheet: connected and paired
 * devices, switching, and the way to the management on the Audio tab. Rows keep the earbuds' order, so a switch
 * only changes status texts instead of moving rows between groups.
 */
@Composable
internal fun MultipointPanel(state: UiState, onConnect: (String) -> Unit, onManage: () -> Unit) = Card(Modifier.fillMaxWidth()) {
    val devices = state.earbuds.devices
    val connected = devices.count { it.isConnected }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        Text(stringResource(R.string.multipoint_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(
            pluralStringResource(R.plurals.multipoint_connected, connected, connected),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    SwitchHint(devices, state.deviceMeta, state.switching, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
    for (d in devices) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(d.shownName(state.deviceMeta), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            DeviceStatus(d, state.switching)
        }
        SwitchAction(d, state.switching, state.connected, onConnect)
    }
    TextButton(onClick = onManage, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) { Text(stringResource(R.string.multipoint_manage)) }
}

/** state: 01 known, 02 connecting, 03 connected, bit 0x04 = active audio source (07). */
internal val PairedDevice.isConnected get() = state and 0x03 == 0x03

@StringRes
internal fun deviceStatus(d: PairedDevice, switching: String?) = when {
    d.isConnected && d.state and 0x04 != 0 -> R.string.device_ui_status_active
    d.isConnected -> R.string.device_ui_status_connected
    switching == d.mac || d.state == 0x02 -> R.string.device_ui_status_connecting
    else -> R.string.device_ui_status_paired
}

/** Status line of a device; crossfades on change and is announced by TalkBack (the switch takes seconds). */
@Composable
internal fun DeviceStatus(d: PairedDevice, switching: String?) {
    val res = deviceStatus(d, switching)
    Crossfade(res, animationSpec = tween(150), label = "deviceStatus") { r ->
        Text(
            stringResource(r),
            style = MaterialTheme.typography.labelMedium,
            color = if (r == R.string.device_ui_status_connecting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** "Verbinden" for a device that is not connected; fixed width, so the name beside it does not reflow. */
@Composable
internal fun SwitchAction(d: PairedDevice, switching: String?, enabled: Boolean, onConnect: (String) -> Unit, trailing: @Composable () -> Unit = {}) =
    Box(Modifier.widthIn(min = 96.dp), contentAlignment = Alignment.CenterEnd) {
        // Hidden instead of greyed out while a switch runs: the only action then is waiting
        if (!d.isConnected && switching == null && d.state != 0x02) {
            TextButton(onClick = { onConnect(d.mac) }, enabled = enabled) { Text(stringResource(R.string.device_ui_connect)) }
        } else trailing()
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
