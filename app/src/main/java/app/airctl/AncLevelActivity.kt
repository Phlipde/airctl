package app.airctl

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.airctl.ui.AncCard

/** Opened by long-pressing the Quick Settings tile: sound mode and ANC strength. */
class AncLevelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        earbuds.refresh()
        setContent {
            val ctx = LocalContext.current
            val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            val state by earbuds.state.collectAsStateWithLifecycle()
            MaterialTheme(colorScheme = scheme) {
                // Tap outside the card closes the dialog
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f))
                        .clickable(remember { MutableInteractionSource() }, indication = null) { finish() },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier.padding(12.dp)
                            .clickable(remember { MutableInteractionSource() }, indication = null) { }
                            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.extraLarge)
                            .padding(8.dp),
                    ) {
                        if (state.connected) {
                            AncCard(state.earbuds, true, earbuds::setAnc)
                        } else {
                            Text(
                                if (state.busy) "Verbinde …" else "Nicht verbunden",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                            Button(
                                onClick = { startActivity(Intent(this@AncLevelActivity, MainActivity::class.java)); finish() },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) { Text("App öffnen") }
                        }
                        TextButton(onClick = ::finish, modifier = Modifier.align(Alignment.End)) { Text("Fertig") }
                    }
                }
            }
        }
    }
}
