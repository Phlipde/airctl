package app.airctl.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.airctl.R
import app.airctl.UiState
import app.airctl.protocol.Codes
import app.airctl.protocol.shownName

/**
 * Sound and multipoint on the overview as two rows of one card, built like the list under Mehr (title, current
 * value, chevron). Both only show and link: sound opens the Audio tab, multipoint its sheet (one place per control).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OverviewLinks(state: UiState, onSound: () -> Unit, onDevices: () -> Unit) = Card(Modifier.fillMaxWidth()) {
    val e = state.earbuds
    val res = LocalResources.current
    val rowColors = ListItemDefaults.colors(containerColor = Color.Transparent)
    val chevron = @Composable { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) }
    e.eqPreset?.let { preset ->
        val custom = e.eqCustom?.takeIf { preset == Codes.EQ_CUSTOM }
        val value = listOfNotNull(
            res.eqName(preset),
            custom?.let { (b, t) -> "${stringResource(R.string.audio_eq_bass)} ${signed(b)} · ${stringResource(R.string.audio_eq_treble)} ${signed(t)}" },
        ).joinToString(" · ")
        ListItem(
            onClick = onSound,
            leadingContent = { Icon(painterResource(R.drawable.ic_tab_audio), contentDescription = null) },
            supportingContent = { Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingContent = chevron,
            colors = rowColors,
        ) { Text(stringResource(R.string.audio_eq_title)) }
    }
    if (e.eqPreset != null && e.devices.isNotEmpty()) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
    if (e.devices.isNotEmpty()) {
        // Connected devices by name, the active one first; the count is in the title
        val connected = e.devices.filter { it.isConnected }.sortedByDescending { it.state and 0x04 != 0 }
        ListItem(
            onClick = onDevices,
            leadingContent = { Icon(painterResource(R.drawable.ic_dev_other), contentDescription = null) },
            supportingContent = {
                Text(
                    connected.joinToString(" · ") { it.shownName(state.deviceMeta) }.ifEmpty { stringResource(R.string.device_ui_status_paired) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = chevron,
            colors = rowColors,
        ) { Text(stringResource(R.string.main_multipoint_title) + " · " + stringResource(R.string.main_multipoint_connected, connected.size, e.devices.size)) }
        SwitchHint(e.devices, state.deviceMeta, state.switching, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
    }
}

private fun signed(v: Int) = if (v > 0) "+$v" else "$v"
