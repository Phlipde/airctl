package app.airctl.ui

import app.airctl.exportConfig
import app.airctl.importConfig
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import app.airctl.BatterySample
import app.airctl.DischargeEntry
import app.airctl.airApp
import app.airctl.BuildConfig
import app.airctl.R
import app.airctl.Earbuds
import app.airctl.UiState
import app.airctl.protocol.AppConfig
import app.airctl.protocol.Diagnostics

/** Export/import of the settings with a preview before anything changes (PRD Phase 2). */
@Composable
internal fun ConfigCard(
    state: UiState,
    vm: Earbuds,
    onBackgroundChange: (Boolean) -> Unit,
    onNotificationChange: (Boolean) -> Unit,
) = SectionCard(stringResource(R.string.config_ui_title)) {
    val ctx = LocalContext.current
    val res = LocalResources.current
    var pending by remember { mutableStateOf<AppConfig?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var withHistory by rememberSaveable { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        message = runCatching {
            val app = ctx.airApp
            val config = vm.exportConfig().let { c ->
                if (!withHistory) c
                else c.copy(batteryLog = app.batteryHistory.load(0).map { it.encode() }, discharges = app.dischargeLog.load().map { it.encode() })
            }
            ctx.contentResolver.openOutputStream(uri)!!.use { it.write(config.encode().toByteArray()) }
            ctx.getString(R.string.config_ui_saved)
        }.getOrElse { ctx.getString(R.string.config_ui_save_failed, it.message) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching { ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }.getOrNull()
        pending = text?.let(AppConfig::decode)
        if (pending == null) message = ctx.getString(R.string.config_ui_invalid)
    }
    var info by remember { mutableStateOf(false) }
    InfoLabel(stringResource(R.string.config_ui_export_label), info) { info = !info }
    HintText(
        stringResource(R.string.config_ui_export_hint),
        info,
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(withHistory, role = Role.Checkbox) { withHistory = it },
    ) {
        Checkbox(checked = withHistory, onCheckedChange = null)
        Text(stringResource(R.string.config_ui_with_history), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
    Row {
        TextButton(onClick = { save.launch(ctx.getString(R.string.config_ui_file_name)) }) { Text(stringResource(R.string.config_ui_export)) }
        TextButton(onClick = { open.launch(arrayOf("text/plain", "application/octet-stream")) }) { Text(stringResource(R.string.config_ui_import)) }
    }
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    pending?.let { c ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.config_ui_import_title)) },
            text = {
                Column {
                    for (line in res.configSummary(c)) Text("• $line")
                    if (!state.connected) Text(
                        stringResource(R.string.config_ui_offline),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.importConfig(c)
                    ctx.airApp.batteryHistory.import(c.batteryLog.mapNotNull(BatterySample::decode))
                    ctx.airApp.dischargeLog.import(c.discharges.mapNotNull(DischargeEntry::decode))
                    c.background?.takeIf { it != state.background }?.let(onBackgroundChange)
                    c.notification?.takeIf { it != state.showNotification }?.let(onNotificationChange)
                    message = ctx.getString(R.string.config_ui_applied)
                    pending = null
                }) { Text(stringResource(R.string.config_ui_apply)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.config_ui_cancel)) } },
        )
    }
}

/** Diagnostic report: preview first, then share (MACs shortened). */
@Composable
internal fun DiagnosticsButton(state: UiState, vm: Earbuds) {
    val ctx = LocalContext.current
    var report by remember { mutableStateOf<String?>(null) }
    TextButton(onClick = {
        report = Diagnostics.report(
            listOf(
                ctx.getString(R.string.config_ui_diag_app) to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                ctx.getString(R.string.config_ui_diag_phone) to "${Build.MANUFACTURER} ${Build.MODEL}",
                ctx.getString(R.string.config_ui_diag_link) to state.link.toString(),
            ),
            state.earbuds,
            vm.logText(),
        )
    }) { Text(stringResource(R.string.config_ui_diag_button)) }
    report?.let { text ->
        AlertDialog(
            onDismissRequest = { report = null },
            title = { Text(stringResource(R.string.config_ui_diag_title)) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.config_ui_diag_note), style = MaterialTheme.typography.bodySmall)
                    Text(text, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.config_ui_diag_share_title)))
                    report = null
                }) { Text(stringResource(R.string.config_ui_diag_share)) }
            },
            dismissButton = { TextButton(onClick = { report = null }) { Text(stringResource(R.string.config_ui_diag_close)) } },
        )
    }
}
