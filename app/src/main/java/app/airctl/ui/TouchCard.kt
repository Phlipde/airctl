package app.airctl.ui

import android.content.res.Resources
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.airctl.R
import app.airctl.protocol.Codes
import app.airctl.protocol.EarbudState
import app.airctl.protocol.Gesture
import app.airctl.protocol.color
import kotlinx.coroutines.launch

/** Touch controls: Left | Right switch over a pager; each page shows the bud and its gesture rows. */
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

        val select = { side: Int -> scope.launch { pager.animateScrollToPage(sides.indexOf(side)) }; Unit }
        // targetPage: greys the other bud at once, not halfway through the slide
        val selected = sides[pager.targetPage]
        if (vendorImage("l", e.color) != 0) Row(Modifier.fillMaxWidth().selectableGroup()) {
            for (side in sides) BudChoice(side, side == selected, e.color, Modifier.weight(1f)) { select(side) }
        } else if (sides.size > 1) ChoiceRow(sides, selected, true, select) { res.side(if (it == 1) "L" else "R") }
        HorizontalPager(pager, Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            val side = sides[page]
            Column(Modifier.padding(top = 8.dp)) {
                for (g in e.gestures.filter { it.side == side }) {
                    val shown = changed?.takeIf { applying && it.side == g.side && it.tap == g.tap } ?: g
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = enabled && !applying, role = Role.Button) { editing = g }
                            .padding(8.dp),
                    ) {
                        val color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Box(Modifier.size(44.dp).background(color.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(painterResource(actionIcon(shown.action)), null, Modifier.size(24.dp), tint = color)
                        }
                        Column(Modifier.weight(1f).padding(start = 16.dp)) {
                            Text(tapLabel(res, g.tap), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(res.actionName(shown.action), style = MaterialTheme.typography.titleMedium)
                        }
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

/** One earbud as a button; the side not chosen is grey and faded. */
@Composable
private fun BudChoice(side: Int, selected: Boolean, color: String?, modifier: Modifier, onClick: () -> Unit) {
    val on by animateFloatAsState(if (selected) 1f else 0f, tween(200), label = "bud")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clip(RoundedCornerShape(16.dp)).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(8.dp),
    ) {
        Image(
            painterResource(vendorImage(if (side == 1) "l" else "r", color)), null,
            Modifier.height(200.dp).fillMaxWidth().alpha(0.35f + 0.65f * on),
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(on) }),
        )
        Text(
            LocalResources.current.side(if (side == 1) "L" else "R"),
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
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
                        Icon(painterResource(actionIcon(code)), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(res.actionName(code), Modifier.weight(1f).padding(horizontal = 16.dp))
                        RadioButton(selected = g.action == code, onClick = null)
                    }
                }
            }
        }
    }
