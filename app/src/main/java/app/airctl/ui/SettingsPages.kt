package app.airctl.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.airctl.BuildConfig
import app.airctl.Earbuds
import app.airctl.EarbudsService
import app.airctl.Prefs
import app.airctl.R
import app.airctl.UiState
import app.airctl.protocol.DeviceMeta
import app.airctl.protocol.meshHours
import app.airctl.removeDevice
import app.airctl.resetMesh
import app.airctl.setBatteryProtect
import app.airctl.setBatterySaver
import app.airctl.setDeviceColor
import app.airctl.setDeviceMeta
import app.airctl.setEarbudColors
import app.airctl.setEqCustom
import app.airctl.setGesture
import app.airctl.setMultipoint
import app.airctl.setRules
import app.airctl.setWearDetect
import app.airctl.switchDevice

/** The gear's list and every subpage, also those opened from the home cards. */
@Composable
fun SettingsPages(
    page: Page,
    state: UiState,
    vm: Earbuds,
    contentPadding: PaddingValues,
    onPage: (Page) -> Unit,
    onBackgroundChange: (Boolean) -> Unit,
    onNotificationChange: (Boolean) -> Unit,
) {
    val e = state.wanted
    val on = state.connected
    SubPage(page, contentPadding, onBack = { onPage(page.parent ?: Page.Home) }) {
        when (page) {
            Page.Settings -> {
                item { SettingsIndex(state, onPage) }
                if (on) item { OutlinedButton(onClick = { vm.disconnect(); onPage(Page.Home) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.main_disconnect)) } }
            }
            Page.Equalizer -> item { EqualizerCard(e, on, vm::setEqCustom) }
            Page.Devices -> item {
                DevicesCard(e, state.deviceMeta, on, state.switching, vm::switchDevice, vm::setMultipoint, vm::setDeviceColor, vm::removeDevice, vm::setDeviceMeta)
            }
            Page.Touch -> item { if (e.gestures.isEmpty()) NeedsConnection() else TouchCard(e, on, 0x01A1 in state.pending, vm::setGesture) }
            Page.Care -> {
                if (e.wearDetect == null && e.batteryProtect == null && e.meshHours == null) item { NeedsConnection() }
                e.wearDetect?.let { item { WearCard(it, on, vm::setWearDetect) } }
                e.batteryProtect?.let { item { ProtectCard(it, on, vm::setBatteryProtect) } }
                if (e.meshHours != null) item { MeshCard(e, on, vm::resetMesh) }
            }
            Page.Find -> {
                item { FindToneCard(state) }
                if (!on) item { LastSeenCard() }
                item { LastSeenSetting() }
            }
            Page.Rules -> item { RulesCard(state, vm::setRules) }
            Page.Battery -> {
                item { BatteryStatsCard(state) }
                item { AgingCard(e.left?.charging == true || e.right?.charging == true) }
                item { HintText(stringResource(R.string.settings_battery_gaps)) }
            }
            Page.App -> {
                item { AppearanceCard(state, vm) }
                item { BackgroundCard(state, onBackgroundChange, onNotificationChange, vm::setBatterySaver) }
            }
            Page.Backup -> item { ConfigCard(state, vm, onBackgroundChange, onNotificationChange) }
            Page.About -> item { AboutCard(state, vm) { onPage(Page.Debug) } }
            Page.Home, Page.Debug -> Unit // own screens
        }
    }
}

@Composable
private fun NeedsConnection() =
    Text(stringResource(R.string.settings_needs_connection), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))

/** Two short groups; each entry says where it stands. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsIndex(state: UiState, onPage: (Page) -> Unit) {
    val res = LocalResources.current
    val earbuds = listOf(
        Page.Touch to stringResource(R.string.more_touch_summary),
        Page.Care to stringResource(R.string.settings_care_summary),
        Page.Find to stringResource(R.string.settings_find_summary),
        Page.Rules to if (state.rules.isEmpty()) stringResource(R.string.more_rules_none) else pluralStringResource(R.plurals.more_rules_count, state.rules.size, state.rules.size),
        Page.Battery to stringResource(R.string.settings_battery_summary),
    )
    val app = listOf(
        Page.App to stringResource(R.string.more_app_summary, res.onOff(state.background)),
        Page.Backup to stringResource(R.string.more_backup_summary),
        Page.About to stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
    )
    for ((group, entries) in listOf(R.string.more_group_earbuds to earbuds, R.string.more_group_app to app)) {
        Text(
            stringResource(group),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp).semantics { heading() },
        )
        Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            for ((page, summary) in entries) ListItem(
                onClick = { onPage(page) },
                supportingContent = { Text(summary) },
                trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            ) { Text(stringResource(page.title)) }
        }
    }
}

@Composable
private fun AppearanceCard(state: UiState, vm: Earbuds) = SectionCard(stringResource(R.string.main_display_title)) {
    state.selected?.let { d ->
        InfoLabel(stringResource(R.string.settings_earbuds_name))
        AliasField(d.address, state.deviceMeta[d.address] ?: DeviceMeta(), d.name) { vm.setDeviceMeta(d.address, it) }
    }
    SettingRow(stringResource(R.string.main_earbud_colors), null, state.earbudColors, vm::setEarbudColors)
}

/** Diagnostics for developers only: 7 taps on the version, like Android's developer options. */
@Composable
private fun AboutCard(state: UiState, vm: Earbuds, onOpenDebug: () -> Unit) = SectionCard(null) {
    val prefs = Prefs.of(LocalContext.current)
    var dev by remember { mutableStateOf(prefs.getBoolean(Prefs.DEV_MODE, false)) }
    var taps by remember { mutableIntStateOf(0) }
    val line = Modifier.fillMaxWidth().padding(vertical = 12.dp)
    Text(
        stringResource(R.string.settings_version, "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"),
        modifier = Modifier.clickable(enabled = !dev) {
            if (++taps >= 7) { dev = true; prefs.edit().putBoolean(Prefs.DEV_MODE, true).apply() }
        }.then(line),
    )
    state.selected?.let { Text(stringResource(R.string.settings_model, it.name), modifier = line) }
    Text(stringResource(R.string.main_firmware, state.earbuds.firmware ?: stringResource(R.string.main_firmware_unknown)), modifier = line)
    if (dev) {
        DiagnosticsButton(state, vm)
        TextButton(onClick = onOpenDebug) { Text(stringResource(R.string.main_open_debug)) }
    }
}

@Composable
private fun BackgroundCard(state: UiState, onBackgroundChange: (Boolean) -> Unit, onNotificationChange: (Boolean) -> Unit, onSaverChange: (Boolean) -> Unit) =
    SectionCard(stringResource(R.string.main_bg_title)) {
        SettingRow(stringResource(R.string.main_bg_keep), stringResource(R.string.main_bg_keep_hint), state.background, onBackgroundChange)
        SettingRow(
            stringResource(R.string.main_bg_notif),
            stringResource(R.string.main_bg_notif_hint),
            state.showNotification, onNotificationChange, enabled = state.background,
        )
        if (state.background && !state.showNotification) {
            val ctx = LocalContext.current
            // Turning the silent channel off hides the notification; the service keeps running
            TextButton(onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, EarbudsService.CHANNEL_SILENT),
                )
            }) { Text(stringResource(R.string.main_bg_hide)) }
        }
        SettingRow(stringResource(R.string.battery_saver_title), stringResource(R.string.battery_saver_info), state.batterySaver, onSaverChange)
    }
