package app.airctl.ui

import androidx.compose.ui.semantics.clearAndSetSemantics
import app.airctl.Earbuds
import app.airctl.UiState
import android.content.Intent
import android.provider.Settings
import app.airctl.EarbudsService
import app.airctl.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.clickable
import app.airctl.protocol.PairedDevice
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.DeviceType
import app.airctl.protocol.shownName
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.airctl.protocol.Battery
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture
import app.airctl.protocol.heroImage
import app.airctl.vendorImage
import app.airctl.protocol.color
import app.airctl.protocol.meshHours
import app.airctl.protocol.MESH_REMIND_HOURS
import kotlin.math.roundToInt

/** Wear detection switch and the microphone-mesh cleaning reminder. */
@Composable
internal fun CareCard(e: EarbudState, enabled: Boolean, onWear: (Boolean) -> Unit, onMeshCleaned: () -> Unit) = SectionCard(stringResource(R.string.device_ui_care_title)) {
    e.wearDetect?.let { wear ->
        SettingRow(
            stringResource(R.string.device_ui_wear_detect),
            stringResource(R.string.device_ui_wear_detect_hint),
            wear, onWear, enabled,
        )
    }
    e.meshHours?.let { hours ->
        var confirm by remember { mutableStateOf(false) }
        val due = hours >= MESH_REMIND_HOURS
        Text(
            if (due) stringResource(R.string.device_ui_mesh_due, hours) else stringResource(R.string.device_ui_mesh_ok, hours, MESH_REMIND_HOURS),
            style = MaterialTheme.typography.bodySmall,
            color = if (due) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = if (e.wearDetect != null) 12.dp else 0.dp),
        )
        TextButton(onClick = { confirm = true }, enabled = enabled && hours > 0) { Text(stringResource(R.string.device_ui_mesh_reset)) }
        if (confirm) {
            AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text(stringResource(R.string.device_ui_mesh_reset_title)) },
                text = { Text(stringResource(R.string.device_ui_mesh_reset_text)) },
                confirmButton = { TextButton(onClick = { onMeshCleaned(); confirm = false }) { Text(stringResource(R.string.device_ui_mesh_reset_confirm)) } },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.device_ui_cancel)) } },
            )
        }
    }
}

// Case LED colour per index, values as in the official app's device list
internal val ledColors = linkedMapOf(
    1 to (R.string.device_ui_led_orange to Color(0xFFFFB74A)), 2 to (R.string.device_ui_led_blue to Color(0xFF5F5BFF)),
    3 to (R.string.device_ui_led_yellow to Color(0xFFF2FF5C)), 4 to (R.string.device_ui_led_pink to Color(0xFFFF96C8)),
    5 to (R.string.device_ui_led_turquoise to Color(0xFF3DFBEF)),
)

@Composable
internal fun DevicesCard(
    e: EarbudState,
    meta: Map<String, DeviceMeta>,
    enabled: Boolean,
    switching: String?,
    onConnect: (String) -> Unit,
    onMultipoint: (Boolean) -> Unit,
    onColor: (String, Int) -> Unit,
    onRemove: (String) -> Unit,
    onMeta: (String, DeviceMeta) -> Unit,
) = SectionCard(stringResource(R.string.device_ui_title)) {
    var open by remember { mutableStateOf<String?>(null) }
    val res = LocalResources.current
    e.multipoint?.let { multi ->
        SettingRow(
            stringResource(R.string.device_ui_multipoint),
            stringResource(R.string.device_ui_multipoint_hint),
            multi, onMultipoint, enabled,
        )
    }
    for (d in e.devices) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(R.string.device_ui_details)) { open = d.mac }.padding(vertical = 8.dp),
        ) {
            Icon(painterResource(deviceIcon(meta[d.mac]?.type)), contentDescription = meta[d.mac]?.type?.let(res::deviceType), modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.shownName(meta))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Colour alone says nothing to a screen reader: name it
                    val colorName = stringResource(ledColors[d.color]?.first ?: R.string.device_ui_led_unknown)
                    val colorDesc = stringResource(R.string.device_ui_case_color, colorName)
                    Box(
                        Modifier.size(8.dp).background(ledColors[d.color]?.second ?: Color.Gray, CircleShape)
                            .semantics { contentDescription = colorDesc },
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        // state: 01 known, 02 connecting, 03 connected, bit 0x04 = active audio source (07)
                        stringResource(when {
                            switching == d.mac || d.state == 0x02 -> R.string.device_ui_status_connecting
                            d.state and 0x03 != 0x03 -> R.string.device_ui_status_paired
                            d.state and 0x04 != 0 -> R.string.device_ui_status_active
                            else -> R.string.device_ui_status_connected
                        }),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Same action as "Verbinden" in the official app's device switcher (0x0345)
            if (d.state and 0x03 != 0x03 && switching != d.mac && d.state != 0x02) {
                TextButton(onClick = { onConnect(d.mac) }, enabled = enabled && switching == null) { Text(stringResource(R.string.device_ui_connect)) }
            } else {
                Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clearAndSetSemantics {})
            }
        }
    }
    e.devices.firstOrNull { it.mac == open }?.let { d ->
        DeviceSheet(d, meta[d.mac] ?: DeviceMeta(), enabled, { onColor(d.mac, it) }, { onRemove(d.mac); open = null }, { onMeta(d.mac, it) }) { open = null }
    }
}

internal fun deviceIcon(type: DeviceType?) = when (type) {
    DeviceType.Phone -> R.drawable.ic_dev_phone
    DeviceType.Tablet -> R.drawable.ic_dev_tablet
    DeviceType.Laptop -> R.drawable.ic_dev_laptop
    DeviceType.Desktop -> R.drawable.ic_dev_desktop
    else -> R.drawable.ic_dev_other
}
