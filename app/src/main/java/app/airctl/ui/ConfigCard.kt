package app.airctl.ui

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
import app.airctl.BuildConfig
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
) = SectionCard("Einstellungen sichern") {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<AppConfig?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        message = runCatching {
            ctx.contentResolver.openOutputStream(uri)!!.use { it.write(vm.exportConfig().encode().toByteArray()) }
            "Gespeichert."
        }.getOrElse { "Speichern fehlgeschlagen: ${it.message}" }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching { ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }.getOrNull()
        pending = text?.let(AppConfig::decode)
        if (pending == null) message = "Keine gültige Sicherung dieser App (oder von einer neueren Version)."
    }
    var info by remember { mutableStateOf(false) }
    InfoLabel("Als Textdatei sichern", info) { info = !info }
    HintText(
        "Enthält App-Schalter, eigene Gerätenamen und -typen sowie die Earbud-Einstellungen " +
            "(Geräuschsteuerung, Klang, Touch, Trageerkennung, optimiertes Laden).",
        info,
    )
    Row {
        TextButton(onClick = { save.launch("airctl-einstellungen.txt") }) { Text("Exportieren …") }
        TextButton(onClick = { open.launch(arrayOf("text/plain", "application/octet-stream")) }) { Text("Importieren …") }
    }
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    pending?.let { c ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Sicherung übernehmen?") },
            text = {
                Column {
                    for (line in c.summary()) Text("• $line")
                    if (!state.connected) Text(
                        "Earbuds nicht verbunden: nur die App-Einstellungen werden übernommen.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.importConfig(c)
                    c.background?.takeIf { it != state.background }?.let(onBackgroundChange)
                    c.notification?.takeIf { it != state.showNotification }?.let(onNotificationChange)
                    message = "Übernommen."
                    pending = null
                }) { Text("Übernehmen") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Abbrechen") } },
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
                "App" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                "Telefon" to "${Build.MANUFACTURER} ${Build.MODEL}",
                "Verbindung" to state.link.toString(),
            ),
            state.earbuds,
            vm.logText(),
        )
    }) { Text("Diagnosebericht …") }
    report?.let { text ->
        AlertDialog(
            onDismissRequest = { report = null },
            title = { Text("Diagnosebericht") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text("Wird nur geteilt, wenn du es auswählst. MAC-Adressen sind gekürzt, Seriennummer und Geräteliste ausgeblendet.", style = MaterialTheme.typography.bodySmall)
                    Text(text, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    ctx.startActivity(Intent.createChooser(send, "Diagnosebericht teilen"))
                    report = null
                }) { Text("Teilen") }
            },
            dismissButton = { TextButton(onClick = { report = null }) { Text("Schließen") } },
        )
    }
}
