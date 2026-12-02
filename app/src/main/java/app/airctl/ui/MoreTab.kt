package app.airctl.ui

import app.airctl.setGesture
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import app.airctl.removeDevice
import app.airctl.resetMesh
import app.airctl.setDeviceColor
import app.airctl.setDeviceMeta
import app.airctl.setEarbudColors
import app.airctl.setMultipoint
import app.airctl.setRules
import app.airctl.setWearDetect
import app.airctl.setBatteryProtect
import app.airctl.setBatterySaver
import app.airctl.protocol.meshHours
import app.airctl.switchDevice
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.foundation.layout.PaddingValues
import app.airctl.Earbuds
import app.airctl.EarbudsService
import app.airctl.Prefs
import app.airctl.R
import app.airctl.UiState
import app.airctl.protocol.firmwareShort

/** Subpages of the Mehr tab (PRD SCR-MORE-01): the index lists them, each shows the existing cards. */
enum class MorePage(@StringRes val title: Int) {
    Touch(R.string.audio_touch_title),
    Care(R.string.device_ui_care_title),
    Rules(R.string.rules_title),
    App(R.string.more_app_title),
    Backup(R.string.config_ui_title),
    Info(R.string.main_info_title),
}

/** Subpages slide in a little from the right and back out to the right, so forward and back read as such. */
@Composable
fun MoreTab(
    state: UiState,
    vm: Earbuds,
    contentPadding: PaddingValues,
    page: MorePage?,
    onPage: (MorePage?) -> Unit,
    onBackgroundChange: (Boolean) -> Unit,
    onNotificationChange: (Boolean) -> Unit,
    onOpenDebug: () -> Unit,
) = AnimatedContent(
    page,
    transitionSpec = {
        val forward = targetState != null
        (slideInHorizontally(tween(200)) { if (forward) it / 6 else -it / 6 } + fadeIn(tween(200))) togetherWith
            (slideOutHorizontally(tween(200)) { if (forward) -it / 6 else it / 6 } + fadeOut(tween(120)))
    },
    label = "more",
) { p -> MorePageContent(state, vm, contentPadding, p, onPage, onBackgroundChange, onNotificationChange, onOpenDebug) }

@Composable
private fun MorePageContent(
    state: UiState,
    vm: Earbuds,
    contentPadding: PaddingValues,
    page: MorePage?,
    onPage: (MorePage?) -> Unit,
    onBackgroundChange: (Boolean) -> Unit,
    onNotificationChange: (Boolean) -> Unit,
    onOpenDebug: () -> Unit,
) {
    val e = state.earbuds
    val on = state.connected
    if (page == null) return TabColumn(contentPadding) { item { MoreIndex(state, onPage) } }
    val title = stringResource(page.title)
    // A card whose title equals the page title would repeat it right under the header
    CompositionLocalProvider(LocalPageTitle provides title) {
        TabColumn(contentPadding) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onPage(null) }) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.more_back))
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                }
            }
            when (page) {
                MorePage.Touch -> item { TouchCard(e, on, 0x01A1 in state.applying, vm::setGesture) }
                MorePage.Care -> {
                    e.wearDetect?.let { item { WearCard(it, on, vm::setWearDetect) } }
                    e.batteryProtect?.let { item { ProtectCard(it, on, vm::setBatteryProtect) } }
                    if (e.meshHours != null) item { MeshCard(e, on, vm::resetMesh) }
                }
                MorePage.Rules -> item { RulesCard(state, vm::setRules) }
                MorePage.App -> {
                    item {
                        SectionCard(stringResource(R.string.main_display_title)) {
                            SettingRow(stringResource(R.string.main_earbud_colors), null, state.earbudColors, vm::setEarbudColors)
                        }
                    }
                    item { BackgroundCard(state, onBackgroundChange, onNotificationChange, vm::setBatterySaver) }
                }
                MorePage.Backup -> item { ConfigCard(state, vm, onBackgroundChange, onNotificationChange) }
                MorePage.Info -> item { InfoCard(state, vm, onOpenDebug) }
            }
        }
    }
}

/** Two short groups instead of seven cards in a row; each entry says where it stands. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MoreIndex(state: UiState, onPage: (MorePage) -> Unit) {
    val e = state.earbuds
    val res = LocalResources.current
    // Device and care data only exist after the earbuds reported them (as before: hidden, not empty)
    val earbuds = listOfNotNull(
        (MorePage.Touch to stringResource(R.string.more_touch_summary)).takeIf { e.gestures.isNotEmpty() },
        (MorePage.Care to e.wearDetect?.let { stringResource(R.string.config_wear_detect, res.onOff(it)) }).takeIf { e.wearDetect != null || e.meshUnits != null || e.batteryProtect != null },
        MorePage.Rules to if (state.rules.isEmpty()) stringResource(R.string.more_rules_none) else pluralStringResource(R.plurals.more_rules_count, state.rules.size, state.rules.size),
    )
    val app = listOf(
        MorePage.App to stringResource(R.string.more_app_summary, res.onOff(state.background)),
        MorePage.Backup to stringResource(R.string.more_backup_summary),
        MorePage.Info to stringResource(R.string.main_firmware, e.firmwareShort ?: stringResource(R.string.main_firmware_unknown)),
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
                supportingContent = summary?.let { { Text(it) } },
                trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            ) { Text(stringResource(page.title)) }
        }
    }
}

@Composable
private fun InfoCard(state: UiState, vm: Earbuds, onOpenDebug: () -> Unit) = SectionCard(stringResource(R.string.main_info_title)) {
    // Debug console for developers only: 7 taps on the firmware line, like Android's developer options
    val prefs = Prefs.of(LocalContext.current)
    var dev by remember { mutableStateOf(prefs.getBoolean(Prefs.DEV_MODE, false)) }
    var taps by remember { mutableIntStateOf(0) }
    Text(
        stringResource(R.string.main_firmware, state.earbuds.firmware ?: stringResource(R.string.main_firmware_unknown)),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth().clickable(enabled = !dev, onClickLabel = null) {
            if (++taps >= 7) { dev = true; prefs.edit().putBoolean(Prefs.DEV_MODE, true).apply() }
        }.padding(vertical = 8.dp),
    )
    DiagnosticsButton(state, vm)
    if (dev) TextButton(onClick = onOpenDebug) { Text(stringResource(R.string.main_open_debug)) }
}

@Composable
private fun BackgroundCard(state: UiState, onBackgroundChange: (Boolean) -> Unit, onNotificationChange: (Boolean) -> Unit, onSaverChange: (Boolean) -> Unit) =
    SectionCard(stringResource(R.string.main_bg_title)) {
        SettingRow(
            stringResource(R.string.main_bg_keep),
            stringResource(R.string.main_bg_keep_hint),
            state.background, onBackgroundChange,
        )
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
        // How often the app asks the earbuds; moved here from the battery history (user), effect shown directly
        SettingRow(
            stringResource(R.string.battery_saver_title),
            null,
            state.batterySaver, onSaverChange,
            status = stringResource(R.string.battery_saver_info),
        )
    }
