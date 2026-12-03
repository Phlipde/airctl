package app.airctl

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.airctl.protocol.heroImage
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import app.airctl.ui.percent
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.airctl.protocol.Battery
import app.airctl.ui.NoiseControls

/** Opened by long-pressing the Quick Settings tile: sound mode, Aus and ANC strength in a bottom sheet. */
class AncLevelActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        earbuds.refresh()
        setContent {
            val ctx = LocalContext.current
            val res = LocalResources.current
            val state by earbuds.state.collectAsStateWithLifecycle()
            val e = state.earbuds
            app.airctl.ui.AirTheme {
                ModalBottomSheet(
                    onDismissRequest = ::finish,
                    sheetState = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("AIR+ 3", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            Text(
                                when {
                                    state.connected -> listOfNotNull(
                                        e.left?.let { "L ${it.text(res)}" }, e.right?.let { "R ${it.text(res)}" }, e.case?.let { "${res.getString(R.string.case_label)} ${it.text(res)}" },
                                    ).joinToString("  ·  ")
                                    state.busy -> res.getString(R.string.link_connecting)
                                    else -> res.getString(R.string.main_not_connected)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val hero = remember(state.connected, e) { vendorImage(ctx, e.heroImage(state.connected)) }
                        if (hero != 0) {
                            Image(
                                painterResource(hero),
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().height(120.dp).padding(top = 12.dp),
                            )
                        }
                        Column(Modifier.padding(top = 20.dp, bottom = 8.dp)) {
                            if (state.connected) {
                                NoiseControls(state.wanted, true, earbuds::setAnc)
                            } else {
                                Button(onClick = ::openApp) { Text(stringResource(R.string.main_open_app)) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            if (state.connected) TextButton(onClick = ::openApp) { Text(stringResource(R.string.main_more_in_app)) }
                            TextButton(onClick = ::finish) { Text(stringResource(R.string.main_done)) }
                        }
                    }
                }
            }
        }
    }

    private fun Battery.text(res: Resources) = res.percent(percent) + if (charging) " ⚡︎" else ""

    private fun openApp() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
