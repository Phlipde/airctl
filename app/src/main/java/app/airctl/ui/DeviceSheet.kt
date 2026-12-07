package app.airctl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.DeviceType
import app.airctl.R
import app.airctl.protocol.PairedDevice

/** Device details (PRD SCR-MORE-03 to 06): local alias and type, case LED colour, remove. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DeviceSheet(
    d: PairedDevice,
    meta: DeviceMeta,
    enabled: Boolean,
    onColor: (Int) -> Unit,
    onRemove: () -> Unit,
    onMeta: (DeviceMeta) -> Unit,
    onDismiss: () -> Unit,
) = ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    var removing by remember { mutableStateOf(false) }
    val res = LocalResources.current
    // Expanded and above the keyboard, or the keyboard covers the name field and Save (S25 2026-12-07)
    Column(Modifier.imePadding().padding(horizontal = 24.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
        Text(meta.alias ?: d.name, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.device_ui_bt_name, d.name), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Label(stringResource(R.string.device_ui_alias))
        AliasField(d.mac, meta, d.name, onMeta)

        Label(stringResource(R.string.device_ui_type))
        FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            for (t in DeviceType.entries) {
                FilterChip(
                    selected = meta.type == t,
                    onClick = { onMeta(meta.copy(type = t.takeIf { meta.type != t })) },
                    label = { Text(res.deviceType(t)) },
                    leadingIcon = { Icon(painterResource(deviceIcon(t)), contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }
        }

        Label(stringResource(R.string.device_ui_case_color_label))
        FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            for ((idx, pair) in ledColors) {
                FilterChip(
                    selected = idx == d.color,
                    onClick = { if (idx != d.color) onColor(idx) },
                    enabled = enabled,
                    label = { Text(stringResource(pair.first)) },
                    leadingIcon = { Box(Modifier.size(14.dp).background(pair.second, CircleShape)) },
                )
            }
        }
        Hint(stringResource(R.string.device_ui_case_color_hint))

        // The active source is the phone in use; removing it would cut this very connection
        val active = d.state and 0x04 != 0
        OutlinedButton(onClick = { removing = true }, enabled = enabled && !active, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
            Text(stringResource(if (active) R.string.device_ui_remove_active else R.string.device_ui_remove))
        }
    }
    if (removing) {
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text(stringResource(R.string.device_ui_remove_title, meta.alias ?: d.name)) },
            text = { Text(stringResource(R.string.device_ui_remove_text)) },
            confirmButton = { TextButton(onClick = { removing = false; onRemove() }) { Text(stringResource(R.string.device_ui_remove_confirm)) } },
            dismissButton = { TextButton(onClick = { removing = false }) { Text(stringResource(R.string.device_ui_cancel)) } },
        )
    }
}

/** Name shown in this app only; empty = the Bluetooth name. */
@Composable
internal fun AliasField(mac: String, meta: DeviceMeta, placeholder: String, onMeta: (DeviceMeta) -> Unit) {
    var alias by remember(mac) { mutableStateOf(meta.alias.orEmpty()) }
    val save = { onMeta(meta.copy(alias = alias.trim().ifEmpty { null })) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            alias, { alias = it.take(40) }, singleLine = true, placeholder = { Text(placeholder) }, modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
        )
        TextButton(onClick = save, enabled = alias.trim() != meta.alias.orEmpty()) {
            Text(stringResource(R.string.device_ui_save))
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))

@Composable
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
