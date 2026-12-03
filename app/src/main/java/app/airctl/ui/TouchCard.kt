package app.airctl.ui

import android.content.res.Resources
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.airctl.R
import app.airctl.protocol.Codes
import app.airctl.protocol.color
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture
import kotlinx.coroutines.launch

/** Touch controls: Left | Right switch over a pager; each page shows the bud and its gesture rows. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TouchCard(e: EarbudState, enabled: Boolean, applying: Boolean, onSet: (Gesture) -> Unit) = SectionCard(stringResource(R.string.audio_touch_title)) {
    val res = LocalResources.current
    val sides = listOf(1, 2).filter { s -> e.gestures.any { it.side == s } }
    if (sides.isNotEmpty()) {
        val snackbar = LocalSnackbar.current
        val scope = rememberCoroutineScope() // outlives the sheet, so the snackbar survives its closing
        val pager = rememberPagerState { sides.size }
        var editing by remember { mutableStateOf<Gesture?>(null) }
        var changed by remember { mutableStateOf<Gesture?>(null) } // last gesture sent, to show the new value while applying

        if (sides.size > 1) Row(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier.fillMaxWidth(),
        ) {
            sides.forEachIndexed { i, s ->
                ToggleButton(
                    checked = pager.currentPage == i,
                    onCheckedChange = { scope.launch { pager.animateScrollToPage(i) } },
                    shapes = if (i == 0) ButtonGroupDefaults.connectedLeadingButtonShapes() else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                ) { Text(res.side(if (s == 1) "L" else "R")) }
            }
        }
        HorizontalPager(pager, Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            val side = sides[page]
            Column(Modifier.padding(top = 8.dp)) {
                val img = vendorImage(if (side == 1) "l" else "r", e.color)
                if (img != 0) Image(
                    painterResource(img), null,
                    Modifier.height(120.dp).fillMaxWidth().padding(bottom = 8.dp),
                )
                for (g in e.gestures.filter { it.side == side }) {
                    val shown = changed?.takeIf { applying && it.side == g.side && it.tap == g.tap } ?: g
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clickable(enabled = enabled && !applying, role = Role.Button) { editing = g }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(tapLabel(res, g.tap), modifier = Modifier.weight(1f))
                        Text(
                            res.actionName(shown.action),
                            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        editing?.let { g ->
            val caps = e.gestureCaps[g.side to g.tap]
            // caps == null: the mask is unknown, so do not offer "off" (the earbuds only allow it on triple tap)
            val actions = Codes.actionsFor(caps).filter { it != 0x01 || caps != null }
            ActionSheet(g, actions, onDismiss = { editing = null }) { new ->
                editing = null
                if (new.action == g.action) return@ActionSheet
                changed = new
                onSet(new)
                val msg = res.getString(R.string.touch_changed, tapLabel(res, g.tap), res.actionName(new.action))
                val undo = res.getString(R.string.touch_undo)
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    if (snackbar.showSnackbar(msg, undo, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) onSet(g)
                }
            }
        }
    }
}

private fun tapLabel(res: Resources, tap: Int) = res.getString(if (tap == 2) R.string.audio_tap_double else R.string.audio_tap_triple)

private val GROUPS = listOf(
    R.string.touch_group_playback to listOf(0x02, 0x05, 0x06),
    R.string.touch_group_volume to listOf(0x03, 0x04),
    R.string.touch_group_modes to listOf(0x10, 0x11, 0x13, 0x14),
    R.string.touch_group_other to listOf(0x07, 0x0D),
    R.string.touch_group_off to listOf(0x01),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionSheet(g: Gesture, actions: List<Int>, onDismiss: () -> Unit, onApply: (Gesture) -> Unit) =
    ModalBottomSheet(onDismissRequest = onDismiss) {
        val res = LocalResources.current
        val known = GROUPS.flatMap { it.second }
        // unknown codes join "other"
        val groups = GROUPS.map { (title, codes) ->
            title to actions.filter { it in codes || (title == R.string.touch_group_other && it !in known) }
        }.filter { it.second.isNotEmpty() }
        Text(
            stringResource(R.string.audio_touch_sheet_title, res.side(if (g.side == 1) "L" else "R"), tapLabel(res, g.tap)),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyColumn(Modifier.padding(top = 8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            for ((title, codes) in groups) {
                item(key = "h$title") {
                    Text(
                        stringResource(title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
                    )
                }
                for (code in codes) item(key = code) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(selected = g.action == code, role = Role.RadioButton) { onApply(g.copy(action = code)) }
                            .padding(horizontal = 24.dp),
                    ) {
                        RadioButton(selected = g.action == code, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(res.actionName(code))
                    }
                }
            }
        }
    }
