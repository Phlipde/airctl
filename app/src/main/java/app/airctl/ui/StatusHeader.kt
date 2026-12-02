package app.airctl.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import app.airctl.Earbuds
import app.airctl.UiState
import app.airctl.transport.LinkState
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.airctl.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Errors float one layer above the page (elevated card at the top) instead of pushing header and content down.
 */
@Composable
fun ErrorOverlay(state: UiState, vm: Earbuds, modifier: Modifier = Modifier) {
    // Keep the last text while the card fades out after "OK"
    var last by remember { mutableStateOf<String?>(null) }
    state.error?.let { last = it }
    val msg = last ?: return
    // An info, not an alarm: it goes away by itself; a failed connection with "Retry" stays until handled
    val retry = state.link is LinkState.Failed
    LaunchedEffect(state.error, retry) {
        if (state.error != null && !retry) { delay(INFO_MS); vm.dismissError() }
    }
    AnimatedVisibility(
        state.error != null,
        modifier = modifier,
        enter = slideInVertically(tween(200)) { -it / 2 } + fadeIn(tween(200)),
        exit = fadeOut(tween(150)),
    ) { ErrorCard(msg, state, vm) }
}

@Composable
private fun ErrorCard(msg: String, state: UiState, vm: Earbuds) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(msg, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 4.dp))
            // Primary action on the right, as in Android dialogs
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (state.link is LinkState.Failed) {
                    TextButton(onClick = vm::dismissError) { Text(stringResource(R.string.main_ok)) }
                    TextButton(onClick = vm::connect) { Text(stringResource(R.string.main_retry)) }
                } else {
                    TextButton(onClick = vm::dismissError) { Text(stringResource(R.string.main_ok)) }
                }
            }
        }
    }
}

/** Connection controls shared by all tabs; without the permission [PermissionScreen] takes the page instead. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatusHeader(state: UiState, vm: Earbuds, modifier: Modifier = Modifier.padding(horizontal = 16.dp)) {
    val res = LocalResources.current
    Column(modifier) {
        if (!state.hasPermission) return@Column
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(state.selected?.name ?: stringResource(R.string.main_no_device), style = MaterialTheme.typography.titleMedium)
                if (state.selected != null) {
                    val status = when {
                        state.connected && state.applying.isNotEmpty() -> stringResource(R.string.main_applying)
                        // Quiet meta line (connected devices) only while connected; firmware lives under Mehr
                        state.connected -> listOfNotNull(
                            res.linkLabel(state.link),
                            state.earbuds.devices.count { it.state and 0x03 == 0x03 }.takeIf { it > 1 }?.let { pluralStringResource(R.plurals.main_devices_count, it, it) },
                        ).joinToString(" · ")
                        else -> res.linkLabel(state.link)
                    }
                    val color by animateColorAsState(
                        when (state.link) {
                            is LinkState.Failed -> MaterialTheme.colorScheme.error
                            LinkState.Connected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        tween(150), label = "status",
                    )
                    // The line changes often (Verbinde … → Verbunden, Wird angewendet …): a quick crossfade instead of a jump
                    Crossfade(status, animationSpec = tween(150), label = "status") { Text(it, style = MaterialTheme.typography.labelMedium, color = color) }
                }
            }
            Spacer(Modifier.width(8.dp))
            when {
                state.connected -> OutlinedButton(onClick = { vm.disconnect() }) { Text(stringResource(R.string.main_disconnect)) }
                // The status line already says "Verbinde …"; a spinner instead of a second, disabled label
                state.busy -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(40.dp))
                }
                else -> Button(onClick = vm::connect, enabled = state.selected != null) { Text(stringResource(R.string.main_connect)) }
            }
        }
    }
}

/** How long an info stays before it fades out by itself. */
private const val INFO_MS = 8_000L
