package app.airctl.ui

import app.airctl.setDeviceMeta
import app.airctl.removeDevice
import app.airctl.setDeviceColor
import app.airctl.setMultipoint
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.semantics.Role
import app.airctl.protocol.Codes
import app.airctl.setAnc
import app.airctl.setBatteryProtect
import app.airctl.setBatterySaver
import app.airctl.setEq
import app.airctl.setEqCustom
import app.airctl.setGesture
import app.airctl.switchDevice
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.airctl.Earbuds
import app.airctl.EarbudsService
import app.airctl.R
import app.airctl.Prefs
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import app.airctl.UiState
import app.airctl.protocol.shownName

/** The four bottom tabs (PRD 3.1). */
enum class Tab(@StringRes val label: Int, val icon: Int) {
    Overview(R.string.tab_overview, R.drawable.ic_tab_overview),
    Audio(R.string.tab_audio, R.drawable.ic_tab_audio),
    Battery(R.string.tab_battery, R.drawable.ic_tab_battery),
    More(R.string.tab_more, R.drawable.ic_tab_more),
}

/** Title of the open subpage; a card with the same title leaves it out instead of repeating it. */
internal val LocalPageTitle = compositionLocalOf<String?> { null }

@Composable
internal fun SectionCard(title: String?, content: @Composable () -> Unit) {
    val shown = title?.takeIf { it != LocalPageTitle.current }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            if (shown != null) Text(shown, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            content()
        }
    }
}

@Composable
internal fun TabColumn(contentPadding: PaddingValues, content: LazyListScope.() -> Unit) = LazyColumn(
    // Room at the top: these tabs have no connection header above them (user)
    contentPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
        top = contentPadding.calculateTopPadding() + 24.dp,
        end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
        bottom = contentPadding.calculateBottomPadding(),
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.padding(horizontal = 16.dp),
    content = content,
)

/**
 * Order fixed by the PRD: connection (header) → battery/status → noise control → sound and multipoint. The picture
 * has a fixed height (share of the screen, not of the space left) and the page scrolls: parts that come and go with
 * the connection only change what is below them, nothing above jumps (user: the fitted page moved back and forth).
 */
@Composable
fun OverviewTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues, onOpenAudio: () -> Unit) {
    val e = state.earbuds
    val on = state.connected
    var sheet by rememberSaveable { mutableStateOf(false) }
    // Controls stay while a reconnect runs (short RFCOMM drops), so they do not blink out and in
    var shown by remember { mutableStateOf(on) }
    if (on || !state.busy) shown = on
    BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding)) {
        val image = (maxHeight * 0.3f).coerceIn(MIN_HERO, MAX_HERO)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
            // Connection line only here (user: it repeated itself on the other tabs); the page gives the side padding
            StatusHeader(state, vm, Modifier)
            HeroImage(state.shown, state.live, Modifier.height(image).padding(bottom = 8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BatteryRow(state.shown, state.caseReading, state.live)
                FadeIn(shown) { AncCard(e, on, vm::setAnc) }
                FadeIn(shown && (e.eqPreset != null || e.devices.isNotEmpty())) { OverviewLinks(state, onOpenAudio) { sheet = true } }
            }
        }
    }
    if (sheet && e.devices.isNotEmpty()) {
        MultipointSheet(state, vm::switchDevice, onManage = { sheet = false; onOpenAudio() }, onDismiss = { sheet = false })
    }
}

/** Overview parts that arrive with the connection fade in below the battery row instead of popping up. */
@Composable
private fun FadeIn(visible: Boolean, content: @Composable () -> Unit) =
    AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) { content() }

/** Picture height limits (fixed per screen, so it never resizes while the page changes). */
private val MAX_HERO = 260.dp
/** Smallest picture before the page starts to scroll. */
private val MIN_HERO = 72.dp

@Composable
fun AudioTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues) {
    val e = state.earbuds
    val on = state.connected
    TabColumn(contentPadding) {
        // Sound on top, multipoint below (noise control: overview; touch controls: Mehr)
        if (e.eqPreset != null) item { EqCard(e, on, vm::setEq, vm::setEqCustom) }
        if (e.devices.isNotEmpty() || e.multipoint != null) item {
            DevicesCard(e, state.deviceMeta, on, state.switching, vm::switchDevice, vm::setMultipoint, vm::setDeviceColor, vm::removeDevice, vm::setDeviceMeta)
        }
        if (e.eqPreset == null && e.devices.isEmpty() && e.multipoint == null) item {
            Text(stringResource(R.string.audio_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
fun BatteryTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues) {
    val e = state.earbuds
    TabColumn(contentPadding) {
        item { BatteryCard(state.shown, state.caseReading, state.live) }
        item { BatteryStatsCard(state) }
        item { AgingCard(e.left?.charging == true || e.right?.charging == true) }
    }
}

