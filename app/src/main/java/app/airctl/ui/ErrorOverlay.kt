package app.airctl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.airctl.Earbuds
import app.airctl.R
import app.airctl.UiState
import app.airctl.transport.LinkState
import kotlinx.coroutines.delay

/**
 * A refused setting and the like: an info floating above the page that goes away by itself. A failed connection is
 * not repeated here, the home page says it next to its "Try again" button.
 */
@Composable
fun ErrorOverlay(state: UiState, vm: Earbuds, modifier: Modifier = Modifier) {
    val error = state.error?.takeIf { state.link !is LinkState.Failed }
    // Keep the last text while the card fades out after "OK"
    var last by remember { mutableStateOf("") }
    error?.let { last = it }
    LaunchedEffect(error) {
        if (error != null) { delay(INFO_MS); vm.dismissError() }
    }
    AnimatedVisibility(
        error != null,
        modifier = modifier,
        enter = slideInVertically(tween(200)) { -it / 2 } + fadeIn(tween(200)),
        exit = fadeOut(tween(150)),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
                Text(last, modifier = Modifier.weight(1f))
                TextButton(onClick = vm::dismissError) { Text(stringResource(R.string.main_ok)) }
            }
        }
    }
}

/** How long an info stays before it fades out by itself. */
private const val INFO_MS = 8_000L
