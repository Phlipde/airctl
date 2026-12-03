package app.airctl.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.airctl.FindTone
import app.airctl.R
import app.airctl.UiState
import app.airctl.earbuds
import app.airctl.toneBlocked

/** Plays a tone on one earbud to find it; [FindTone] holds the safety rules. */
@Composable
internal fun FindToneCard(state: UiState) = SectionCard(stringResource(R.string.find_title)) {
    val vm = LocalContext.current.earbuds
    var warned by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<Boolean?>(null) }
    // On pause, not on stop: Android may ignore volume changes of an app that is no longer visible
    LifecycleResumeEffect(Unit) { onPauseOrDispose { FindTone.stop() } }
    // The earbuds only report changes, so ask for the current wear status
    LaunchedEffect(state.connected, state.earbuds.wearDetect) { if (state.connected) vm.sendFrame(0x0304, ByteArray(0), "Ton") }

    Text(stringResource(R.string.find_limit), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (left in listOf(true, false)) {
            SideButton(left, FindTone.playing == left, toneBlocked(state, left), Modifier.weight(1f)) {
                if (FindTone.playing == left) FindTone.stop() else if (warned) FindTone.start(vm, left) else asking = left
            }
        }
    }
    FindTone.error?.let {
        Text(
            stringResource(it),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    asking?.let { left ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(stringResource(R.string.find_warn_title)) },
            text = { Text(stringResource(R.string.find_warn_text)) },
            confirmButton = {
                TextButton(onClick = { asking = null; warned = true; FindTone.start(vm, left) }) { Text(stringResource(R.string.find_warn_play)) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(R.string.find_warn_cancel)) } },
        )
    }
}

@Composable
private fun SideButton(left: Boolean, playing: Boolean, blocked: Int?, modifier: Modifier, onClick: () -> Unit) = Column(modifier) {
    val corner by animateDpAsState(if (playing) 16.dp else 32.dp, tween(200), label = "corner")
    val desc = stringResource(if (playing) R.string.find_stop_desc else if (left) R.string.find_left_desc else R.string.find_right_desc)
    Button(
        onClick = onClick,
        enabled = playing || blocked == null,
        shape = RoundedCornerShape(corner),
        colors = if (playing) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).semantics { contentDescription = desc },
    ) {
        Text(
            stringResource(if (playing) R.string.find_stop else if (left) R.string.side_left else R.string.side_right),
            style = MaterialTheme.typography.titleMedium,
        )
    }
    if (blocked != null) Text(
        stringResource(blocked),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
    )
}
